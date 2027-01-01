package ma.upf.medicare.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestTemplate;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.wait.strategy.Wait;

import java.io.IOException;
import java.net.ServerSocket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Test d'intégration globale E3 autonome avec Testcontainers (PostgreSQL 16, MongoDB 7, Artemis) :
 * Config Server + Discovery Server + 4 véritables microservices + API Gateway (profil integration).
 */
class E3GlobalRoutingIT {

    private final RestTemplate restTemplate = new RestTemplate();

    @Test
    void shouldRegisterAllFourRealServicesAndRouteThroughGateway() throws Exception {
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

            // Création explicite et vérification JDBC des 3 bases indépendantes
            try (Connection conn = DriverManager.getConnection(
                    "jdbc:postgresql://" + pgHost + ":" + pgPort + "/postgres", pgUser, pgPass);
                 Statement st = conn.createStatement()) {
                for (String db : List.of("pharmacy_db", "lab_db", "billing_db")) {
                    st.execute("CREATE DATABASE " + db);
                }
            }
            for (String db : List.of("pharmacy_db", "lab_db", "billing_db")) {
                try (Connection c = DriverManager.getConnection(
                        "jdbc:postgresql://" + pgHost + ":" + pgPort + "/" + db, pgUser, pgPass)) {
                    assertThat(c.isValid(5)).isTrue();
                }
            }

            String mongoUri = mongo.getReplicaSetUrl("notification_db");
            String artemisUrl = "tcp://" + artemis.getHost() + ":" + artemis.getMappedPort(61616);

            int configPort = findFreePort();
            int eurekaPort = findFreePort();
            int pharmacyPort = findFreePort();
            int labPort = findFreePort();
            int billingPort = findFreePort();
            int notificationPort = findFreePort();

            String mvnCmd = System.getProperty("os.name").toLowerCase().contains("win") ? "mvn.cmd" : "mvn";
            String localRepo = System.getProperty("maven.repo.local", "");
            String repoArg = localRepo.isBlank() ? "" : "-Dmaven.repo.local=" + localRepo;

            Path repoRoot = Path.of("").toAbsolutePath().getParent();
            String configRepoUri = repoRoot.resolve("gateway").resolve("config-repository").toUri().toString();

            Process configProc = null;
            Process eurekaProc = null;
            Process pharmacyProc = null;
            Process labProc = null;
            Process billingProc = null;
            Process notificationProc = null;

            try {
                configProc = startChildMvn(mvnCmd, repoRoot.resolve("gateway/config-server/pom.xml").toString(), repoArg,
                        "--server.port=" + configPort,
                        "--CONFIG_REPOSITORY_LOCATION=" + configRepoUri);

                eurekaProc = startChildMvn(mvnCmd, repoRoot.resolve("gateway/discovery-server/pom.xml").toString(), repoArg,
                        "--server.port=" + eurekaPort,
                        "--eureka.server.wait-time-in-ms-when-sync-empty=0",
                        "--eureka.server.response-cache-update-interval-ms=200",
                        "--eureka.server.enable-self-preservation=false");

                String configUrl = "http://localhost:" + configPort;
                String eurekaBase = "http://localhost:" + eurekaPort;
                String eurekaUrl = eurekaBase + "/eureka/";

                awaitHealth(configProc, "config-server-it.log", configUrl + "/actuator/health", 60_000);
                awaitHealth(eurekaProc, "discovery-server-it.log", eurekaBase + "/actuator/health", 60_000);

                pharmacyProc = startChildMvn(mvnCmd, repoRoot.resolve("services/pharmacy-service/pom.xml").toString(), repoArg,
                        "--spring.profiles.active=integration",
                        "--SERVER_PORT=" + pharmacyPort,
                        "--server.port=" + pharmacyPort,
                        "--CONFIG_SERVER_URL=" + configUrl,
                        "--EUREKA_URL=" + eurekaUrl,
                        "--eureka.instance.non-secure-port=" + pharmacyPort,
                        "--spring.datasource.url=jdbc:postgresql://" + pgHost + ":" + pgPort + "/pharmacy_db",
                        "--spring.datasource.username=" + pgUser,
                        "--spring.datasource.password=" + pgPass,
                        "--spring.artemis.broker-url=" + artemisUrl,
                        "--spring.artemis.user=medicare",
                        "--spring.artemis.password=medicare");

                labProc = startChildMvn(mvnCmd, repoRoot.resolve("services/lab-service/pom.xml").toString(), repoArg,
                        "--spring.profiles.active=integration",
                        "--SERVER_PORT=" + labPort,
                        "--server.port=" + labPort,
                        "--CONFIG_SERVER_URL=" + configUrl,
                        "--EUREKA_URL=" + eurekaUrl,
                        "--eureka.instance.non-secure-port=" + labPort,
                        "--spring.datasource.url=jdbc:postgresql://" + pgHost + ":" + pgPort + "/lab_db",
                        "--spring.datasource.username=" + pgUser,
                        "--spring.datasource.password=" + pgPass,
                        "--spring.artemis.broker-url=" + artemisUrl,
                        "--spring.artemis.user=medicare",
                        "--spring.artemis.password=medicare");

                billingProc = startChildMvn(mvnCmd, repoRoot.resolve("services/billing-service/pom.xml").toString(), repoArg,
                        "--spring.profiles.active=integration",
                        "--SERVER_PORT=" + billingPort,
                        "--server.port=" + billingPort,
                        "--CONFIG_SERVER_URL=" + configUrl,
                        "--EUREKA_URL=" + eurekaUrl,
                        "--eureka.instance.non-secure-port=" + billingPort,
                        "--spring.datasource.url=jdbc:postgresql://" + pgHost + ":" + pgPort + "/billing_db",
                        "--spring.datasource.username=" + pgUser,
                        "--spring.datasource.password=" + pgPass,
                        "--spring.artemis.broker-url=" + artemisUrl,
                        "--spring.artemis.user=medicare",
                        "--spring.artemis.password=medicare");

                notificationProc = startChildMvn(mvnCmd, repoRoot.resolve("services/notification-service/pom.xml").toString(), repoArg,
                        "--spring.profiles.active=integration",
                        "--SERVER_PORT=" + notificationPort,
                        "--server.port=" + notificationPort,
                        "--CONFIG_SERVER_URL=" + configUrl,
                        "--EUREKA_URL=" + eurekaUrl,
                        "--eureka.instance.non-secure-port=" + notificationPort,
                        "--spring.mongodb.uri=" + mongoUri,
                        "--spring.mail.host=" + mailhog.getHost(),
                        "--spring.mail.port=" + mailhog.getMappedPort(1025),
                        "--spring.mail.properties.mail.smtp.auth=false",
                        "--spring.mail.properties.mail.smtp.starttls.enable=false",
                        "--spring.artemis.broker-url=" + artemisUrl,
                        "--spring.artemis.user=medicare",
                        "--spring.artemis.password=medicare");

                awaitHealth(pharmacyProc, "pharmacy-service-it.log", "http://localhost:" + pharmacyPort + "/actuator/health", 180_000);
                awaitHealth(labProc, "lab-service-it.log", "http://localhost:" + labPort + "/actuator/health", 180_000);
                awaitHealth(billingProc, "billing-service-it.log", "http://localhost:" + billingPort + "/actuator/health", 180_000);
                awaitHealth(notificationProc, "notification-service-it.log", "http://localhost:" + notificationPort + "/actuator/health", 180_000);

                for (String app : new String[]{"PHARMACY-SERVICE", "LAB-SERVICE", "BILLING-SERVICE", "NOTIFICATION-SERVICE"}) {
                    awaitEurekaApp(eurekaBase + "/eureka/apps/" + app, 30_000);
                }

                SpringApplication gwApp = new SpringApplication(GatewayApplication.class);
                try (ConfigurableApplicationContext gwCtx = gwApp.run(
                        "--server.port=0",
                        "--spring.profiles.active=integration",
                        "--CONFIG_SERVER_URL=" + configUrl,
                        "--EUREKA_URL=" + eurekaUrl,
                        "--eureka.client.registry-fetch-interval-seconds=1",
                        "--spring.cloud.loadbalancer.cache.enabled=false",
                        "--spring.main.banner-mode=off"
                )) {
                    assertThat(gwCtx.getEnvironment().getProperty("medicare.gateway.config-loaded")).isEqualTo("true");

                    DiscoveryClient dc = gwCtx.getBean(DiscoveryClient.class);
                    long deadline = System.currentTimeMillis() + 30_000;
                    while (System.currentTimeMillis() < deadline &&
                            (dc.getInstances("pharmacy-service").isEmpty()
                                    || dc.getInstances("lab-service").isEmpty()
                                    || dc.getInstances("billing-service").isEmpty()
                                    || dc.getInstances("notification-service").isEmpty())) {
                        Thread.sleep(300);
                    }

                    int gwPort = Integer.parseInt(gwCtx.getEnvironment().getProperty("local.server.port"));
                    String gwBase = "http://localhost:" + gwPort;

                    assertThat(restTemplate.getForEntity(gwBase + "/pharmacy/api/v1/medicaments", String.class).getStatusCode())
                            .isEqualTo(HttpStatus.OK);
                    assertThat(restTemplate.getForEntity(gwBase + "/lab/api/v1/analyses", String.class).getStatusCode())
                            .isEqualTo(HttpStatus.OK);
                    assertThat(restTemplate.getForEntity(gwBase + "/billing/api/v1/factures", String.class).getStatusCode())
                            .isEqualTo(HttpStatus.OK);
                    org.springframework.http.HttpHeaders notifHeaders = new org.springframework.http.HttpHeaders();
                    notifHeaders.set("X-User-Id", "medecin1");
                    assertThat(restTemplate.exchange(
                            gwBase + "/notifications/api/v1/notifications",
                            org.springframework.http.HttpMethod.GET,
                            new org.springframework.http.HttpEntity<>(notifHeaders),
                            String.class).getStatusCode()).isEqualTo(HttpStatus.OK);

                    // Stop lab-service and verify 503 via Gateway
                    stopProcess(labProc);
                    labProc = null;
                    assertThatThrownBy(() -> restTemplate.getForEntity(gwBase + "/lab/api/v1/analyses", String.class))
                            .isInstanceOf(HttpServerErrorException.ServiceUnavailable.class);
                }
            } finally {
                stopProcess(notificationProc);
                stopProcess(billingProc);
                stopProcess(labProc);
                stopProcess(pharmacyProc);
                stopProcess(eurekaProc);
                stopProcess(configProc);
            }
        }
    }

    private Process startChildMvn(String mvnCmd, String pomPath, String repoArg, String... appArgs) throws IOException {
        String argsJoined = String.join(" ", appArgs);
        ProcessBuilder pb = repoArg.isBlank()
                ? new ProcessBuilder(mvnCmd, "-f", pomPath, "spring-boot:run", "-Dspring-boot.run.arguments=" + argsJoined)
                : new ProcessBuilder(mvnCmd, "-f", pomPath, repoArg, "spring-boot:run", "-Dspring-boot.run.arguments=" + argsJoined);
        pb.environment().putIfAbsent("POSTGRES_USER", "medicare");
        pb.environment().putIfAbsent("POSTGRES_PASSWORD", "medicare");
        pb.redirectErrorStream(true);
        String logName = Path.of(pomPath).getParent().getFileName().toString() + "-it.log";
        pb.redirectOutput(Path.of("target", logName).toFile());
        return pb.start();
    }

    private void awaitHealth(Process proc, String logFileName, String url, long timeoutMs) throws InterruptedException, IOException {
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (System.currentTimeMillis() < deadline) {
            if (!proc.isAlive()) {
                Path logPath = Path.of("target", logFileName);
                String tail = Files.exists(logPath)
                        ? String.join("\n", Files.readAllLines(logPath).stream().skip(Math.max(0, Files.readAllLines(logPath).size() - 25)).toList())
                        : "no log";
                throw new IllegalStateException("Process exited early (" + proc.exitValue() + ") for " + url + ":\n" + tail);
            }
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

    private void awaitEurekaApp(String url, long timeoutMs) throws InterruptedException {
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (System.currentTimeMillis() < deadline) {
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
        throw new IllegalStateException("App not registered in Eureka at " + url);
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
