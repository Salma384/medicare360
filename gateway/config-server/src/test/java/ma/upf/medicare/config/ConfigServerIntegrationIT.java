package ma.upf.medicare.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.cloud.config.server.config.ConfigServerAutoConfiguration;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestTemplate;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(
        classes = ConfigServerApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT
)
class ConfigServerIntegrationIT {

    @LocalServerPort
    private int serverPort;

    private final RestTemplate restTemplate = new RestTemplate();

    @Test
    void configServerShouldServeAllServicesAndRealConfigClientShouldImportProperties() throws Exception {
        String baseUrl = "http://localhost:" + serverPort;

        // 1. Actuator Health HTTP 200 & UP
        ResponseEntity<String> health = restTemplate.getForEntity(baseUrl + "/actuator/health", String.class);
        assertThat(health.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(health.getBody()).contains("\"status\":\"UP\"");

        // 2. Real config-repository endpoints for all 4 microservices
        for (String service : new String[]{"pharmacy-service", "lab-service", "billing-service", "notification-service"}) {
            ResponseEntity<String> resp = restTemplate.getForEntity(baseUrl + "/" + service + "/default", String.class);
            assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(resp.getBody()).contains(service + ".yaml");
            assertThat(resp.getBody()).contains("application.yaml");
            assertThat(resp.getBody()).doesNotContain("BEGIN PRIVATE KEY");
        }

        // 3. Unknown application returns empty propertySources
        ResponseEntity<String> unknown = restTemplate.getForEntity(baseUrl + "/unknown-service/default", String.class);
        assertThat(unknown.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(unknown.getBody()).contains("\"name\":\"unknown-service\"");

        // 4. Real Spring Cloud Config Client importing from this Config Server
        SpringApplication clientApp = new SpringApplication(TestConfigClientApp.class);
        clientApp.setDefaultProperties(Map.of(
                "spring.application.name", "pharmacy-service",
                "spring.cloud.config.enabled", "true",
                "spring.config.import", "configserver:" + baseUrl,
                "spring.main.web-application-type", "none",
                "spring.main.banner-mode", "off"
        ));

        try (ConfigurableApplicationContext clientContext = clientApp.run()) {
            Environment env = clientContext.getEnvironment();
            assertThat(env.getProperty("management.endpoints.web.exposure.include")).isEqualTo("health,info");
            assertThat(env.getProperty("pharmacy.alertes.scheduler.enabled")).isEqualTo("true");
        }

        // 5. Profile-specific property override with isolated temp repository
        Path tempRepo = Files.createTempDirectory("config-repo-it");
        try {
            Files.writeString(tempRepo.resolve("demo-service.yaml"), "demo:\n  value: default-val\n");
            Files.writeString(tempRepo.resolve("demo-service-docker.yaml"), "demo:\n  value: docker-val\n");

            SpringApplication isolatedServer = new SpringApplication(ConfigServerApplication.class);
            try (ConfigurableApplicationContext isoCtx = isolatedServer.run(
                    "--server.port=0",
                    "--spring.profiles.active=native",
                    "--spring.cloud.config.server.native.search-locations=" + tempRepo.toUri(),
                    "--spring.main.banner-mode=off"
            )) {
                int isoPort = Integer.parseInt(isoCtx.getEnvironment().getProperty("local.server.port"));
                ResponseEntity<String> dockerProfile = restTemplate.getForEntity(
                        "http://localhost:" + isoPort + "/demo-service/docker", String.class);
                assertThat(dockerProfile.getStatusCode()).isEqualTo(HttpStatus.OK);
                assertThat(dockerProfile.getBody()).contains("docker-val");
            }
        } finally {
            Files.walk(tempRepo)
                    .sorted((a, b) -> b.compareTo(a))
                    .forEach(p -> p.toFile().delete());
        }
    }

    @EnableAutoConfiguration(exclude = ConfigServerAutoConfiguration.class)
    static class TestConfigClientApp {
    }
}
