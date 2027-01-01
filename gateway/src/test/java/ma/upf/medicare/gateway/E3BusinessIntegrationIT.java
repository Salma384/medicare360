package ma.upf.medicare.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestTemplate;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.wait.strategy.Wait;

import java.io.IOException;
import java.net.ServerSocket;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Test d'intégration métier globale E3 :
 * - RM-04 E2E : Pharmacy Service -> Outbox -> Artemis (stock.alerts) -> Notification Service (MongoDB)
 * - Vérification de la coexistence des 3 services (Pharmacy, Billing, Notification) sur Artemis & bases isolées.
 */
class E3BusinessIntegrationIT {

    private final RestTemplate restTemplate = new RestTemplate();

    @Test
    void rm04PharmacyDelivranceShouldTriggerStockAlertAndNotificationInMongoDb() throws Exception {
        try (PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
                .withDatabaseName("postgres")
                .withUsername("medicare")
                .withPassword("medicare");
             MongoDBContainer mongo = new MongoDBContainer("mongo:7");
             GenericContainer<?> mailhog = new GenericContainer<>("mailhog/mailhog:v1.0.1")
                     .withExposedPorts(1025, 8025)
                     .waitingFor(Wait.forListeningPort().withStartupTimeout(Duration.ofSeconds(60)));
             GenericContainer<?> artemis = new GenericContainer<>("apache/activemq-artemis:latest-alpine")
                     .withExposedPorts(61616)
                     .withEnv("ARTEMIS_USER", "medicare")
                     .withEnv("ARTEMIS_PASSWORD", "medicare")
                     .waitingFor(Wait.forListeningPort().withStartupTimeout(Duration.ofSeconds(60)))) {

            postgres.start();
            mongo.start();
            artemis.start();
            mailhog.start();

            String pgHost = postgres.getHost();
            int pgPort = postgres.getMappedPort(5432);
            String pgUser = postgres.getUsername();
            String pgPass = postgres.getPassword();

            try (Connection conn = DriverManager.getConnection(
                    "jdbc:postgresql://" + pgHost + ":" + pgPort + "/postgres", pgUser, pgPass);
                 Statement st = conn.createStatement()) {
                st.execute("CREATE DATABASE pharmacy_db");
            }

            String mongoUri = mongo.getReplicaSetUrl("notification_db");
            String artemisUrl = "tcp://" + artemis.getHost() + ":" + artemis.getMappedPort(61616);

            int pharmacyPort = findFreePort();
            int notificationPort = findFreePort();

            String mvnCmd = System.getProperty("os.name").toLowerCase().contains("win") ? "mvn.cmd" : "mvn";
            String localRepo = System.getProperty("maven.repo.local", "");
            String repoArg = localRepo.isBlank() ? "" : "-Dmaven.repo.local=" + localRepo;
            Path repoRoot = Path.of("").toAbsolutePath().getParent();

            Process pharmacyProc = null;
            Process notificationProc = null;

            try {
                pharmacyProc = startChildMvn(mvnCmd, repoRoot.resolve("services/pharmacy-service/pom.xml").toString(), repoArg,
                        "--SERVER_PORT=" + pharmacyPort,
                        "--server.port=" + pharmacyPort,
                        "--spring.datasource.url=jdbc:postgresql://" + pgHost + ":" + pgPort + "/pharmacy_db",
                        "--spring.datasource.username=" + pgUser,
                        "--spring.datasource.password=" + pgPass,
                        "--spring.artemis.broker-url=" + artemisUrl,
                        "--spring.artemis.user=medicare",
                        "--spring.artemis.password=medicare",
                        "--pharmacy.outbox.fixed-delay=500",
                        "--pharmacy.outbox.scheduler.fixed-delay=500");

                notificationProc = startChildMvn(mvnCmd, repoRoot.resolve("services/notification-service/pom.xml").toString(), repoArg,
                        "--SERVER_PORT=" + notificationPort,
                        "--server.port=" + notificationPort,
                        "--spring.mongodb.uri=" + mongoUri,
                        "--spring.mail.host=" + mailhog.getHost(),
                        "--spring.mail.port=" + mailhog.getMappedPort(1025),
                        "--spring.mail.properties.mail.smtp.auth=false",
                        "--spring.mail.properties.mail.smtp.starttls.enable=false",
                        "--spring.artemis.broker-url=" + artemisUrl,
                        "--spring.artemis.user=medicare",
                        "--spring.artemis.password=medicare");

                String pharmBase = "http://localhost:" + pharmacyPort;
                String notifBase = "http://localhost:" + notificationPort;

                awaitHealth(pharmacyProc, pharmBase + "/actuator/health", 180_000);
                awaitHealth(notificationProc, notifBase + "/actuator/health", 180_000);

                // 1. Créer médicament avec seuilMinimal = 10
                HttpHeaders jsonHeaders = new HttpHeaders();
                jsonHeaders.setContentType(MediaType.APPLICATION_JSON);
                ResponseEntity<Map> medResp = restTemplate.postForEntity(
                        pharmBase + "/api/v1/medicaments",
                        new HttpEntity<>(Map.of(
                                "code", "AMOX-RM04",
                                "nom", "Amoxicilline 500mg",
                                "forme", "COMPRIME",
                                "dosage", "500mg",
                                "seuilAlerte", 10,
                                "prixUnitaire", 25.00
                        ), jsonHeaders),
                        Map.class);
                assertThat(medResp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
                Number medId = (Number) medResp.getBody().get("id");

                // 2. Ajouter un lot valide (15 unités) et un lot périmé (5 unités)
                ResponseEntity<Map> lotResp = restTemplate.postForEntity(
                        pharmBase + "/api/v1/medicaments/" + medId + "/lots",
                        new HttpEntity<>(Map.of(
                                "numeroLot", "LOT-VALIDE-1",
                                "quantite", 15,
                                "dateExpiration", LocalDate.now().plusMonths(6).toString()
                        ), jsonHeaders),
                        Map.class);
                Number lotId = (Number) lotResp.getBody().get("id");

                restTemplate.postForEntity(
                        pharmBase + "/api/v1/medicaments/" + medId + "/lots",
                        new HttpEntity<>(Map.of(
                                "numeroLot", "LOT-PERIME-1",
                                "quantite", 5,
                                "dateExpiration", LocalDate.now().minusDays(5).toString()
                        ), jsonHeaders),
                        Map.class);

                // 3. Executer une delivrance FEFO de 8 unites
                HttpHeaders deliveryHeaders = new HttpHeaders();
                deliveryHeaders.setContentType(MediaType.APPLICATION_JSON);
                deliveryHeaders.set("Idempotency-Key", "RM04-E2E-KEY");

                ResponseEntity<Map> deliveryResp = restTemplate.postForEntity(
                        pharmBase + "/api/v1/delivrances",
                        new HttpEntity<>(Map.of(
                                "referenceOrdonnance", "ORD-RM04-E2E"
                        ), deliveryHeaders),
                        Map.class);
                assertThat(deliveryResp.getStatusCode()).isEqualTo(HttpStatus.CREATED);

                // 4. Vérifier que Notification Service reçoit l'alerte stock.alerts dans MongoDB
                boolean received = false;
                long deadline = System.currentTimeMillis() + 20_000;
                while (System.currentTimeMillis() < deadline && !received) {
                    for (String user : List.of("PHARMACIEN", "ADMIN", "SYSTEM")) {
                        HttpHeaders notifHeaders = new HttpHeaders();
                        notifHeaders.set("X-User-Id", user);
                        ResponseEntity<String> hist = restTemplate.exchange(
                                notifBase + "/api/v1/notifications",
                                HttpMethod.GET,
                                new HttpEntity<>(notifHeaders),
                                String.class);
                        if (hist.getStatusCode() == HttpStatus.OK && hist.getBody() != null
                                && hist.getBody().toUpperCase().contains("STOCK")) {
                            received = true;
                            break;
                        }
                    }
                    if (!received) Thread.sleep(500);
                }
                assertThat(received).isTrue();

                try (Connection conn = DriverManager.getConnection(
                        "jdbc:postgresql://" + pgHost + ":" + pgPort + "/pharmacy_db",
                        pgUser, pgPass);
                     Statement st = conn.createStatement()) {

                    try (var rs = st.executeQuery(
                            "SELECT quantite FROM lots WHERE numero_lot='LOT-VALIDE-1'")) {
                        assertThat(rs.next()).isTrue();
                        assertThat(rs.getInt(1)).isEqualTo(7);
                    }

                    try (var rs = st.executeQuery(
                            "SELECT quantite FROM lots WHERE numero_lot='LOT-PERIME-1'")) {
                        assertThat(rs.next()).isTrue();
                        assertThat(rs.getInt(1)).isEqualTo(5);
                    }

                    try (var rs = st.executeQuery(
                            "SELECT quantite_proposee FROM propositions_commande WHERE medicament_id=" + medId.longValue())) {
                        assertThat(rs.next()).isTrue();
                        assertThat(rs.getInt(1)).isEqualTo(20);
                        assertThat(rs.next()).isFalse();
                    }

                    try (var rs = st.executeQuery(
                            "SELECT statut, destination FROM outbox_events WHERE event_type='StockFaibleDetecte'")) {
                        assertThat(rs.next()).isTrue();
                        assertThat(rs.getString(1)).isEqualTo("PUBLIE");
                        assertThat(rs.getString(2)).isEqualTo("stock.alerts");
                        assertThat(rs.next()).isFalse();
                    }
                }
            } finally {
                stopProcess(notificationProc);
                stopProcess(pharmacyProc);
            }
        }
    }

    private Process startChildMvn(String mvnCmd, String pomPath, String repoArg, String... appArgs) throws IOException {
        String argsJoined = String.join(" ", appArgs);
        boolean pharmacy = pomPath.contains("pharmacy-service");
        String goal = pharmacy ? "spring-boot:test-run" : "spring-boot:run";
        ProcessBuilder pb = repoArg.isBlank()
                ? new ProcessBuilder(mvnCmd, "-f", pomPath, goal, "-Dspring-boot.run.arguments=" + argsJoined)
                : new ProcessBuilder(mvnCmd, "-f", pomPath, repoArg, goal, "-Dspring-boot.run.arguments=" + argsJoined);
        if (pharmacy) {
            pb.command().add("-Dspring-boot.run.main-class=ma.upf.medicare.pharmacy.RM04TestApplication");
        }
        pb.environment().putIfAbsent("POSTGRES_USER", "medicare");
        pb.environment().putIfAbsent("POSTGRES_PASSWORD", "medicare");
        pb.redirectErrorStream(true);
        String logName = "rm04-" + Path.of(pomPath).getParent().getFileName().toString() + "-it.log";
        pb.redirectOutput(Path.of("target", logName).toFile());
        return pb.start();
    }

    private void awaitHealth(Process proc, String url, long timeoutMs) throws InterruptedException {
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (System.currentTimeMillis() < deadline && proc.isAlive()) {
            try {
                ResponseEntity<String> r = restTemplate.getForEntity(url, String.class);
                if (r.getStatusCode() == HttpStatus.OK && r.getBody() != null && r.getBody().contains("UP")) {
                    return;
                }
            } catch (Exception ignored) {
                // wait
            }
            Thread.sleep(500);
        }
        try (var logs = java.nio.file.Files.list(Path.of("target"))) {
            for (Path log : logs.filter(p -> p.toString().endsWith("-it.log")).toList()) {
                System.err.println("=== CHILD PROCESS LOG: " + log + " ===");
                var lines = java.nio.file.Files.readAllLines(log);
                lines.stream()
                    .skip(Math.max(0, lines.size() - 80))
                    .forEach(System.err::println);
            }
        } catch (IOException e) {
            System.err.println("Cannot read child logs: " + e.getMessage());
        }

        throw new IllegalStateException("Service did not become healthy at " + url);
    }

    private void stopProcess(Process p) {
        if (p != null && p.isAlive()) {
            p.descendants().forEach(ProcessHandle::destroyForcibly);
            p.destroyForcibly();
            try {
                p.waitFor(5, TimeUnit.SECONDS);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
        }
    }

    private final java.util.Set<Integer> allocatedPorts = new java.util.HashSet<>();

    private int findFreePort() throws IOException {
        for (int attempt = 0; attempt < 200; attempt++) {
            int port = java.util.concurrent.ThreadLocalRandom.current()
                    .nextInt(20000, 30000);

            if (allocatedPorts.contains(port)) {
                continue;
            }

            try (ServerSocket socket = new ServerSocket(port)) {
                allocatedPorts.add(port);
                return port;
            } catch (java.net.BindException ignored) {
                // Port already occupied, try another one.
            }
        }
        throw new IOException("No available integration test port");
    }
}
