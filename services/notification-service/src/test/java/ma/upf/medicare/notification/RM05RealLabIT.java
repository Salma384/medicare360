package ma.upf.medicare.notification;

import ma.upf.medicare.notification.document.Notification;
import ma.upf.medicare.notification.repository.NotificationRepository;
import ma.upf.medicare.notification.service.EmailNotificationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.net.ServerSocket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class RM05RealLabIT {

    @org.springframework.boot.test.context.TestConfiguration
    static class RecipientFixture {
        @org.springframework.context.annotation.Bean
        ma.upf.medicare.notification.service.RecipientEmailResolver recipients() {
            return id -> {
                if (!"MED-E2E-1".equals(id)) throw new IllegalArgumentException("Medecin inconnu");
                return "med-e2e-1@medicare360.test";
            };
        }
    }

    @Container
    static final PostgreSQLContainer<?> LAB_POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    @Container
    @ServiceConnection
    static final MongoDBContainer MONGO = new MongoDBContainer("mongo:7.0");

    @Container
    static final GenericContainer<?> ARTEMIS = new GenericContainer<>("apache/activemq-artemis:latest-alpine")
        .withEnv("ARTEMIS_USER", "admin")
        .withEnv("ARTEMIS_PASSWORD", "admin")
        .withExposedPorts(61616)
        .waitingFor(Wait.forLogMessage(".*AMQ221007.*", 1).withStartupTimeout(Duration.ofSeconds(60)));

    @Container
    static final GenericContainer<?> MAILHOG = new GenericContainer<>("mailhog/mailhog:latest")
        .withExposedPorts(1025, 8025)
        .waitingFor(Wait.forListeningPort().withStartupTimeout(Duration.ofSeconds(30)));

    @DynamicPropertySource
    static void dynamicProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.artemis.broker-url",
            () -> "tcp://" + ARTEMIS.getHost() + ":" + ARTEMIS.getMappedPort(61616));
        registry.add("spring.artemis.user", () -> "admin");
        registry.add("spring.artemis.password", () -> "admin");
        registry.add("spring.mail.host", MAILHOG::getHost);
        registry.add("spring.mail.port", () -> MAILHOG.getMappedPort(1025));
    }

    @Autowired
    private JmsTemplate jmsTemplate;

    @Autowired
    private NotificationRepository repository;

    @Autowired
    private EmailNotificationService emailService;

    private Process startRealLabService(int labPort) throws Exception {
        Path labDir = Path.of("..", "lab-service").toAbsolutePath().normalize();
        Path jarPath = labDir.resolve("target/lab-service-0.0.1-SNAPSHOT.jar");
        if (!Files.exists(jarPath)) {
            boolean isWindows = System.getProperty("os.name").toLowerCase().contains("win");
            String mvnCmd = isWindows ? "mvn.cmd" : "mvn";
            ProcessBuilder buildPb = new ProcessBuilder(mvnCmd, "package", "-DskipTests", "-q");
            buildPb.directory(labDir.toFile());
            buildPb.inheritIO();
            int exit = buildPb.start().waitFor();
            if (exit != 0) {
                throw new IllegalStateException("Build lab-service échoué (code " + exit + ")");
            }
        }
        String javaBin = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        String artemisUrl = "tcp://" + ARTEMIS.getHost() + ":" + ARTEMIS.getMappedPort(61616);
        ProcessBuilder pb = new ProcessBuilder(
            javaBin, "-jar", jarPath.toString(),
            "--server.port=" + labPort,
            "--spring.datasource.url=" + LAB_POSTGRES.getJdbcUrl(),
            "--spring.datasource.username=" + LAB_POSTGRES.getUsername(),
            "--spring.datasource.password=" + LAB_POSTGRES.getPassword(),
            "--spring.artemis.broker-url=" + artemisUrl,
            "--spring.artemis.user=admin",
            "--spring.artemis.password=admin",
            "--lab.outbox.fixed-delay=500"
        );
        pb.redirectErrorStream(true);
        pb.redirectOutput(ProcessBuilder.Redirect.DISCARD);
        Process p = pb.start();

        HttpClient http = HttpClient.newHttpClient();
        for (int i = 0; i < 120; i++) {
            try {
                HttpResponse<String> resp = http.send(
                    HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + labPort + "/v3/api-docs")).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
                if (resp.statusCode() == 200) {
                    return p;
                }
            } catch (Exception ignored) {
            }
            Thread.sleep(500);
        }
        p.destroyForcibly();
        throw new IllegalStateException("lab-service n'a pas démarré sur le port " + labPort);
    }

    @Test
    void rm05_veritableLaboratoryVersNotificationEtMailHog() throws Exception {
        int labPort;
        try (ServerSocket ss = new ServerSocket(0)) {
            labPort = ss.getLocalPort();
        }
        Process labProc = startRealLabService(labPort);
        try {
            String refDemande = "DEM-E2E-" + UUID.randomUUID();
            // 1. Envoi demande JMS vers lab.demandes (JSON brut compatible DemandeAnalyseEvent)
            String jsonDemande = """
                {"eventId":"%s","referenceDemande":"%s","referencePatient":"PAT-E2E-1","referenceMedecin":"MED-E2E-1","referenceConsultation":"CONS-E2E-1"}
                """.formatted(UUID.randomUUID(), refDemande);
            jmsTemplate.send("lab.demandes", session -> {
                var msg = session.createTextMessage(jsonDemande);
                msg.setStringProperty("_type", "ma.upf.medicare.lab.messaging.DemandeAnalyseListener$DemandeAnalyseEvent");
                return msg;
            });

            HttpClient http = HttpClient.newHttpClient();
            String base = "http://127.0.0.1:" + labPort + "/api/v1/analyses";
            String demandeId = null;
            String lastBody = "";
            for (int i = 0; i < 60; i++) {
                HttpResponse<String> listResp = http.send(
                    HttpRequest.newBuilder(URI.create(base + "/1")).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
                lastBody = listResp.statusCode() + ":" + listResp.body();
                if (listResp.statusCode() == 200 && listResp.body().contains(refDemande)) {
                    var matcher = java.util.regex.Pattern.compile("\"id\":(\\d+)").matcher(listResp.body());
                    if (matcher.find()) {
                        demandeId = matcher.group(1);
                        break;
                    }
                }
                Thread.sleep(250);
            }
            assertThat(demandeId).as("Demande non trouvée dans lab-service: " + lastBody).isNotNull();

            // 2. Cycle F-20 + résultat critique F-21
            assertThat(http.send(HttpRequest.newBuilder(URI.create(base + "/" + demandeId + "/prelevement"))
                .POST(HttpRequest.BodyPublishers.noBody()).build(), HttpResponse.BodyHandlers.ofString()).statusCode()).isEqualTo(200);
            assertThat(http.send(HttpRequest.newBuilder(URI.create(base + "/" + demandeId + "/demarrer"))
                .POST(HttpRequest.BodyPublishers.noBody()).build(), HttpResponse.BodyHandlers.ofString()).statusCode()).isEqualTo(200);

            long triggerNanos = System.nanoTime();
            String resUrl = base + "/" + demandeId + "/resultats?codeParametre=POTASSIUM&valeur=6.8&unite=mmol/L&normalMin=3.5&normalMax=5.0&critiqueMin=2.5&critiqueMax=6.0";
            assertThat(http.send(HttpRequest.newBuilder(URI.create(resUrl))
                .POST(HttpRequest.BodyPublishers.noBody()).build(), HttpResponse.BodyHandlers.ofString()).statusCode()).isEqualTo(200);

            long startMs = System.currentTimeMillis();
            assertThat(http.send(HttpRequest.newBuilder(URI.create(base + "/" + demandeId + "/valider"))
                .POST(HttpRequest.BodyPublishers.noBody()).build(), HttpResponse.BodyHandlers.ofString()).statusCode()).isEqualTo(200);

            // 3. Vérification réception Notification dans MongoDB + envoi email MailHog < 60s
            Notification notif = null;
            for (int i = 0; i < 40; i++) {
                var list = repository.findAll();
                notif = list.stream().filter(n -> "ResultatCritiqueDetecte".equals(n.getType())
                    && "MED-E2E-1".equals(n.getDestinataireId()) && n.getMessage().contains(refDemande))
                    .findFirst().orElse(null);
                if (notif != null && notif.getEmailSentAt() != null) {
                    break;
                }
                Thread.sleep(250);
            }
            long observedMs = Duration.ofNanos(System.nanoTime() - triggerNanos).toMillis();
            var outboxTrace = LAB_POSTGRES.execInContainer("psql", "-U", LAB_POSTGRES.getUsername(),
                "-d", LAB_POSTGRES.getDatabaseName(), "-Atc",
                "select destination, statut, payload_json from lab_outbox_events order by id");
            System.out.println("RM05 outbox " + outboxTrace.getStdout());
            assertThat(notif).isNotNull();
            assertThat(notif.getEmailSentAt()).isNotNull();
            System.out.printf("RM05 Mongo id=%s recipient=%s payload=%s observedMs=%d%n",
                notif.getId(), notif.getDestinataireId(), notif.getMessage(), observedMs);
            long elapsedMs = System.currentTimeMillis() - startMs;
            assertThat(elapsedMs).isLessThan(60_000L);

            String mailhogUrl = "http://" + MAILHOG.getHost() + ":" + MAILHOG.getMappedPort(8025) + "/api/v2/messages";
            HttpResponse<String> mailResp = http.send(
                HttpRequest.newBuilder(URI.create(mailhogUrl)).GET().build(),
                HttpResponse.BodyHandlers.ofString());
            System.out.printf("RM05 MailHog observedMs=%d%n", Duration.ofNanos(System.nanoTime() - triggerNanos).toMillis());
            assertThat(mailResp.statusCode()).isEqualTo(200);
            assertThat(mailResp.body()).contains("med-e2e-1@medicare360.test").contains("Alerte Critique RM-05");
        } finally {
            labProc.destroy();
            labProc.waitFor();
        }
    }
}
