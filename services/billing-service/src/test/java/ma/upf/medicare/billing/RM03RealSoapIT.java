package ma.upf.medicare.billing;

import ma.upf.medicare.billing.entity.Facture;
import ma.upf.medicare.billing.enums.StatutFacture;
import ma.upf.medicare.billing.integration.MutuelleClient;
import ma.upf.medicare.billing.integration.SoapMutuelleClient;
import ma.upf.medicare.billing.messaging.FacturationListener.FacturationEvent;
import ma.upf.medicare.billing.repository.FactureRepository;
import ma.upf.medicare.billing.service.FactureService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.io.File;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
    "billing.mutuelle.endpoint-url=http://127.0.0.1:18090/ws/mutuelle",
    "billing.mutuelle.retry-delay=1000",
    "billing.mutuelle.cb.wait-duration-open-ms=500"
})
@Testcontainers(disabledWithoutDocker = true)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class RM03RealSoapIT {

    private static final String SOAP_URL = "http://127.0.0.1:18090/ws/mutuelle";

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    @Container
    static final GenericContainer<?> ARTEMIS = new GenericContainer<>("apache/activemq-artemis:latest-alpine")
        .withEnv("ARTEMIS_USER", "admin")
        .withEnv("ARTEMIS_PASSWORD", "admin")
        .withExposedPorts(61616)
        .waitingFor(Wait.forLogMessage(".*AMQ221007.*", 1).withStartupTimeout(Duration.ofSeconds(60)));

    @DynamicPropertySource
    static void artemisProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.artemis.broker-url",
            () -> "tcp://" + ARTEMIS.getHost() + ":" + ARTEMIS.getMappedPort(61616));
        registry.add("spring.artemis.user", () -> "admin");
        registry.add("spring.artemis.password", () -> "admin");
    }

    @TempDir
    Path tempDir;

    @Autowired
    private SoapMutuelleClient soapMutuelleClient;

    @Autowired
    private JmsTemplate jmsTemplate;

    @Autowired
    private FactureRepository factureRepository;

    @Autowired
    private FactureService factureService;

    private Process startRealMutuelleProcess(Path stateFile) throws Exception {
        Path mutuelleDir = Path.of("..", "..", "mutuelle-soap").toAbsolutePath().normalize();
        Path classesDir = mutuelleDir.resolve("target/classes");
        Path cpFile = mutuelleDir.resolve("target/cp.txt");
        if (!Files.exists(classesDir) || !Files.exists(cpFile)) {
            boolean isWindows = System.getProperty("os.name").toLowerCase().contains("win");
            String mvnCmd = isWindows ? "mvn.cmd" : "mvn";
            ProcessBuilder compilePb = new ProcessBuilder(
                mvnCmd, "test-compile", "dependency:build-classpath", "-Dmdep.outputFile=target/cp.txt", "-q"
            );
            compilePb.directory(mutuelleDir.toFile());
            compilePb.inheritIO();
            int exit = compilePb.start().waitFor();
            if (exit != 0) {
                throw new IllegalStateException("Compilation mutuelle-soap échouée (code " + exit + ")");
            }
        }
        String rawCp = Files.readString(cpFile).trim().replace(";", File.pathSeparator).replace(":", File.pathSeparator);
        String cp = classesDir + File.pathSeparator + rawCp;
        String javaBin = Path.of(System.getProperty("java.home"), "bin", "java").toString();

        ProcessBuilder pb = new ProcessBuilder(
            javaBin,
            "-Dmutuelle.soap.url=" + SOAP_URL,
            "-Dmutuelle.storage.path=" + stateFile.toAbsolutePath(),
            "-cp", cp,
            "ma.upf.medicare.mutuelle.MutuelleSoapApplication"
        );
        pb.redirectErrorStream(true);
        Process p = pb.start();

        HttpClient http = HttpClient.newHttpClient();
        for (int i = 0; i < 40; i++) {
            try {
                HttpResponse<String> resp = http.send(
                    HttpRequest.newBuilder(URI.create(SOAP_URL + "?wsdl")).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
                if (resp.statusCode() == 200 && resp.body().contains("calculerRemboursement")) {
                    return p;
                }
            } catch (Exception ignored) {
            }
            Thread.sleep(250);
        }
        p.destroyForcibly();
        throw new IllegalStateException("MutuelleSoapApplication n'a pas démarré sur " + SOAP_URL);
    }

    @Test
    void rm03_veritableSimulateurSoap_plafondPanneRetryAutomatiqueEtPaiementsConcurrents() throws Exception {
        Path stateFile = tempDir.resolve("mutuelle-state.properties");
        Process mutuelleProc = startRealMutuelleProcess(stateFile);
        try {
            // 1. Remboursement nominal (PREMIUM 1000 -> 800 / 200)
            MutuelleClient.Remboursement r1 = soapMutuelleClient.calculerRemboursement(
                "PAT-REAL-1", "PREMIUM", new BigDecimal("1000.00"), "OP-REAL-1");
            assertThat(r1.partMutuelle()).isEqualByComparingTo("800.00");
            assertThat(r1.partPatient()).isEqualByComparingTo("200.00");

            // 2. Plafond partiellement disponible (reste 4200 sur 5000)
            MutuelleClient.Remboursement r2 = soapMutuelleClient.calculerRemboursement(
                "PAT-REAL-1", "PREMIUM", new BigDecimal("6000.00"), "OP-REAL-2");
            assertThat(r2.partMutuelle()).isEqualByComparingTo("4200.00");
            assertThat(r2.partPatient()).isEqualByComparingTo("1800.00");

            // 3. Plafond épuisé -> 0 / 500
            MutuelleClient.Remboursement r3 = soapMutuelleClient.calculerRemboursement(
                "PAT-REAL-1", "PREMIUM", new BigDecimal("500.00"), "OP-REAL-3");
            assertThat(r3.partMutuelle()).isEqualByComparingTo("0.00");
            assertThat(r3.partPatient()).isEqualByComparingTo("500.00");
        } finally {
            mutuelleProc.destroy();
            mutuelleProc.waitFor();
        }

        // 4. Panne réelle du simulateur -> envoi JMS -> EN_ATTENTE_MUTUELLE
        String refOp = "OP-AUTO-" + UUID.randomUUID();
        FacturationEvent event = new FacturationEvent(
            UUID.randomUUID().toString(), "CONSULTATION_CLOTUREE", refOp, "PAT-AUTO-1", "STANDARD", new BigDecimal("1000.00"));
        jmsTemplate.setPubSubDomain(true);
        jmsTemplate.convertAndSend("medicare.events", event);

        Facture enAttente = null;
        for (int i = 0; i < 30; i++) {
            enAttente = factureRepository.findByReferenceOperation(refOp).orElse(null);
            if (enAttente != null) {
                break;
            }
            Thread.sleep(200);
        }
        assertThat(enAttente).isNotNull();
        assertThat(enAttente.getStatut()).isEqualTo(StatutFacture.EN_ATTENTE_MUTUELLE);

        // 5. Redémarrage du véritable simulateur + attente du scheduler automatique (sans appel manuel)
        long restartStartMs = System.currentTimeMillis();
        Process restartedProc = startRealMutuelleProcess(stateFile);
        try {
            Facture regularisee = null;
            for (int i = 0; i < 40; i++) {
                Facture current = factureRepository.findById(enAttente.getId()).orElseThrow();
                if (current.getStatut() == StatutFacture.EMISE) {
                    regularisee = current;
                    break;
                }
                Thread.sleep(250);
            }
            long delayMs = System.currentTimeMillis() - restartStartMs;
            assertThat(regularisee).isNotNull();
            assertThat(regularisee.getPartMutuelle()).isEqualByComparingTo("700.00");
            assertThat(regularisee.getPartPatient()).isEqualByComparingTo("300.00");
            assertThat(delayMs).isLessThan(15_000L);

            // 6. Paiements concurrents : 8 threads tentent de payer 100.00 sur un reste de 300.00 -> exactement 3 réussites
            ExecutorService pool = Executors.newFixedThreadPool(8);
            List<Callable<Boolean>> tasks = new ArrayList<>();
            Long factureId = regularisee.getId();
            for (int i = 0; i < 8; i++) {
                tasks.add(() -> {
                    try {
                        factureService.enregistrerPaiement(factureId, new BigDecimal("100.00"));
                        return true;
                    } catch (Exception ex) {
                        return false;
                    }
                });
            }
            List<Future<Boolean>> results = pool.invokeAll(tasks);
            pool.shutdown();
            int successes = 0;
            for (Future<Boolean> f : results) {
                if (Boolean.TRUE.equals(f.get())) {
                    successes++;
                }
            }
            assertThat(successes).isEqualTo(3);
            Facture finale = factureRepository.findById(factureId).orElseThrow();
            assertThat(finale.getStatut()).isEqualTo(StatutFacture.PAYEE);
            assertThat(finale.getMontantPaye()).isEqualByComparingTo("300.00");
        } finally {
            restartedProc.destroy();
            restartedProc.waitFor();
        }
    }
}
