package ma.upf.medicare.gateway;

import com.netflix.appinfo.ApplicationInfoManager;
import com.netflix.appinfo.InstanceInfo;
import com.netflix.discovery.DiscoveryClient;
import com.netflix.discovery.EurekaClient;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.cloud.commons.util.InetUtils;
import org.springframework.cloud.commons.util.InetUtilsProperties;
import org.springframework.cloud.netflix.eureka.EurekaClientConfigBean;
import org.springframework.cloud.netflix.eureka.EurekaInstanceConfigBean;
import org.springframework.cloud.netflix.eureka.InstanceInfoFactory;
import org.springframework.cloud.netflix.eureka.TimeoutProperties;
import org.springframework.cloud.netflix.eureka.http.DefaultEurekaClientHttpRequestFactorySupplier;
import org.springframework.cloud.netflix.eureka.http.RestClientDiscoveryClientOptionalArgs;
import org.springframework.cloud.netflix.eureka.http.RestClientTransportClientFactories;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestTemplate;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GatewayEurekaConfigIntegrationIT {

    private final RestTemplate restTemplate = new RestTemplate();

    @Test
    void gatewayIntegrationProfileShouldLoadConfigServerAndLoadBalanceViaEureka() throws Exception {
        Path tempRepo = Files.createTempDirectory("gateway-config-it");
        Files.writeString(tempRepo.resolve("api-gateway.yaml"), "medicare:\n  gateway:\n    test-banner: from-config-server\n");

        int configPort = findFreePort();
        int eurekaPort = findFreePort();
        String mvnCmd = System.getProperty("os.name").toLowerCase().contains("win") ? "mvn.cmd" : "mvn";
        String localRepo = System.getProperty("maven.repo.local", "");
        String repoArg = localRepo.isBlank() ? "" : "-Dmaven.repo.local=" + localRepo;

        Process configProc = startChildMvn(mvnCmd, "config-server/pom.xml", repoArg,
                "--server.port=" + configPort,
                "--spring.cloud.config.server.native.search-locations=" + tempRepo.toUri());
        Process eurekaProc = startChildMvn(mvnCmd, "discovery-server/pom.xml", repoArg,
                "--server.port=" + eurekaPort,
                "--eureka.server.wait-time-in-ms-when-sync-empty=0",
                "--eureka.server.response-cache-update-interval-ms=200",
                "--eureka.server.enable-self-preservation=false");

        try {
            String configUrl = "http://localhost:" + configPort;
            String eurekaBase = "http://localhost:" + eurekaPort;
            String eurekaUrl = eurekaBase + "/eureka/";

            awaitHealth(configUrl + "/actuator/health", 45_000);
            awaitHealth(eurekaBase + "/actuator/health", 45_000);

            // Start 2 HTTP test instances for pharmacy-service and register them in Eureka
            AtomicInteger inst1Count = new AtomicInteger(0);
            AtomicInteger inst2Count = new AtomicInteger(0);

            HttpServer s1 = HttpServer.create(new InetSocketAddress(0), 0);
            s1.createContext("/", ex -> {
                inst1Count.incrementAndGet();
                byte[] b = "{\"instance\":1}".getBytes(StandardCharsets.UTF_8);
                ex.getResponseHeaders().set("Content-Type", "application/json");
                ex.sendResponseHeaders(200, b.length);
                try (OutputStream os = ex.getResponseBody()) { os.write(b); }
            });
            s1.start();

            HttpServer s2 = HttpServer.create(new InetSocketAddress(0), 0);
            s2.createContext("/", ex -> {
                inst2Count.incrementAndGet();
                byte[] b = "{\"instance\":2}".getBytes(StandardCharsets.UTF_8);
                ex.getResponseHeaders().set("Content-Type", "application/json");
                ex.sendResponseHeaders(200, b.length);
                try (OutputStream os = ex.getResponseBody()) { os.write(b); }
            });
            s2.start();

            EurekaClient c1 = registerInstance("pharmacy-service", "inst-1", s1.getAddress().getPort(), eurekaUrl);
            EurekaClient c2 = registerInstance("pharmacy-service", "inst-2", s2.getAddress().getPort(), eurekaUrl);

            try {
                awaitEurekaInstances(eurekaBase + "/eureka/apps/PHARMACY-SERVICE", 20_000, "inst-1", "inst-2");
                SpringApplication gatewayApp = new SpringApplication(GatewayApplication.class);
                try (ConfigurableApplicationContext gwCtx = gatewayApp.run(
                        "--server.port=0",
                        "--spring.profiles.active=integration",
                        "--CONFIG_SERVER_URL=" + configUrl,
                        "--EUREKA_URL=" + eurekaUrl,
                        "--eureka.client.registry-fetch-interval-seconds=1",
                        "--spring.cloud.loadbalancer.cache.enabled=false",
                        "--resilience4j.circuitbreaker.configs.default.minimumNumberOfCalls=50",
                        "--spring.main.banner-mode=off"
                )) {
                    assertThat(gwCtx.getEnvironment().getProperty("medicare.gateway.test-banner"))
                            .isEqualTo("from-config-server");

                    int gwPort = Integer.parseInt(gwCtx.getEnvironment().getProperty("local.server.port"));
                    org.springframework.cloud.client.discovery.DiscoveryClient gwDiscovery =
                            gwCtx.getBean(org.springframework.cloud.client.discovery.DiscoveryClient.class);

                    long deadline = System.currentTimeMillis() + 20_000;
                    while (System.currentTimeMillis() < deadline && gwDiscovery.getInstances("pharmacy-service").size() < 2) {
                        Thread.sleep(300);
                    }
                    assertThat(gwDiscovery.getInstances("pharmacy-service")).hasSize(2);

                    String gwUrl = "http://localhost:" + gwPort + "/pharmacy/api/v1/medicaments";
                    for (int i = 0; i < 6; i++) {
                        ResponseEntity<String> r = restTemplate.getForEntity(gwUrl, String.class);
                        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.OK);
                    }
                    assertThat(inst1Count.get()).as("inst1Count").isGreaterThan(0);
                    assertThat(inst2Count.get()).as("inst2Count").isGreaterThan(0);
                    assertThat(inst1Count.get() + inst2Count.get()).isEqualTo(6);

                    // Unavailable service via Eureka returns 503
                    org.assertj.core.api.Assertions.assertThatThrownBy(() ->
                            restTemplate.getForEntity("http://localhost:" + gwPort + "/lab/api/v1/analyses", String.class))
                            .isInstanceOf(org.springframework.web.client.HttpServerErrorException.ServiceUnavailable.class);
                }
            } finally {
                c1.shutdown();
                c2.shutdown();
                s1.stop(0);
                s2.stop(0);
            }
        } finally {
            stopProcess(configProc);
            stopProcess(eurekaProc);
            Files.walk(tempRepo).sorted((a, b) -> b.compareTo(a)).forEach(p -> p.toFile().delete());
        }

        // Fail-fast when Config Server is unavailable
        SpringApplication failFastGw = new SpringApplication(GatewayApplication.class);
        assertThatThrownBy(() -> failFastGw.run(
                "--server.port=0",
                "--spring.profiles.active=integration",
                "--CONFIG_SERVER_URL=http://localhost:19999",
                "--EUREKA_URL=http://localhost:19998/eureka/",
                "--spring.main.banner-mode=off"
        )).isInstanceOf(Exception.class);
    }

    private Process startChildMvn(String mvnCmd, String pomPath, String repoArg, String... appArgs) throws IOException {
        String argsJoined = String.join(" ", appArgs);
        ProcessBuilder pb = repoArg.isBlank()
                ? new ProcessBuilder(mvnCmd, "-f", pomPath, "spring-boot:run", "-Dspring-boot.run.arguments=" + argsJoined)
                : new ProcessBuilder(mvnCmd, "-f", pomPath, repoArg, "spring-boot:run", "-Dspring-boot.run.arguments=" + argsJoined);
        pb.redirectErrorStream(true);
        pb.redirectOutput(ProcessBuilder.Redirect.DISCARD);
        return pb.start();
    }

    private void awaitEurekaInstances(String url, long timeoutMs, String... instanceIds) throws InterruptedException {
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (System.currentTimeMillis() < deadline) {
            try {
                ResponseEntity<String> r = restTemplate.getForEntity(url, String.class);
                String body = r.getBody();
                if (r.getStatusCode() == HttpStatus.OK && body != null) {
                    boolean allPresent = true;
                    for (String id : instanceIds) {
                        if (!body.contains(id)) {
                            allPresent = false;
                            break;
                        }
                    }
                    if (allPresent) return;
                }
            } catch (Exception ignored) {
                // wait for registration
            }
            Thread.sleep(300);
        }
        throw new IllegalStateException("Instances not visible in Eureka at " + url);
    }

    private void awaitHealth(String url, long timeoutMs) throws InterruptedException {
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (System.currentTimeMillis() < deadline) {
            try {
                ResponseEntity<String> r = restTemplate.getForEntity(url, String.class);
                if (r.getStatusCode() == HttpStatus.OK && r.getBody() != null && r.getBody().contains("UP")) {
                    return;
                }
            } catch (Exception ignored) {
                Thread.sleep(500);
            }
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

    private int findFreePort() throws IOException {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        }
    }

    private EurekaClient registerInstance(String appName, String idSuffix, int port, String eurekaUrl) {
        EurekaInstanceConfigBean instCfg = new EurekaInstanceConfigBean(new InetUtils(new InetUtilsProperties()));
        instCfg.setAppname(appName);
        instCfg.setVirtualHostName(appName);
        instCfg.setSecureVirtualHostName(appName);
        instCfg.setInstanceId("localhost:" + appName + ":" + idSuffix + ":" + port);
        instCfg.setHostname("localhost");
        instCfg.setIpAddress("127.0.0.1");
        instCfg.setNonSecurePort(port);
        instCfg.setLeaseRenewalIntervalInSeconds(1);

        InstanceInfo info = new InstanceInfoFactory().create(instCfg);
        ApplicationInfoManager aim = new ApplicationInfoManager(instCfg, info);
        aim.setInstanceStatus(InstanceInfo.InstanceStatus.UP);

        EurekaClientConfigBean clientCfg = new EurekaClientConfigBean();
        clientCfg.setServiceUrl(Map.of(EurekaClientConfigBean.DEFAULT_ZONE, eurekaUrl));
        clientCfg.setRegistryFetchIntervalSeconds(1);
        clientCfg.setInstanceInfoReplicationIntervalSeconds(1);
        clientCfg.setInitialInstanceInfoReplicationIntervalSeconds(0);

        return new DiscoveryClient(
                aim,
                clientCfg,
                new RestClientTransportClientFactories(
                        new RestClientDiscoveryClientOptionalArgs(
                                new DefaultEurekaClientHttpRequestFactorySupplier(new TimeoutProperties(), Set.of()),
                                RestClient::builder)));
    }
}
