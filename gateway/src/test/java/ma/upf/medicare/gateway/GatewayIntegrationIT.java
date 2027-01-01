package ma.upf.medicare.gateway;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestTemplate;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(
        classes = GatewayApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "resilience4j.circuitbreaker.configs.default.slidingWindowSize=4",
                "resilience4j.circuitbreaker.configs.default.minimumNumberOfCalls=4",
                "resilience4j.circuitbreaker.configs.default.failureRateThreshold=50",
                "resilience4j.circuitbreaker.configs.default.waitDurationInOpenState=1s",
                "resilience4j.circuitbreaker.configs.default.permittedNumberOfCallsInHalfOpenState=2"
        }
)
class GatewayIntegrationIT {

    private static HttpServer pharmacyServer;
    private static HttpServer labServer;
    private static HttpServer billingServer;
    private static HttpServer notificationServer;

    private static final AtomicInteger pharmacyGetCount = new AtomicInteger(0);
    private static final AtomicInteger pharmacyPostCount = new AtomicInteger(0);
    private static volatile int pharmacyStatusOverride = 200;

    @LocalServerPort
    private int gatewayPort;

    @Autowired
    private CircuitBreakerRegistry circuitBreakerRegistry;

    private final RestTemplate restTemplate = new RestTemplate();

    @BeforeAll
    static void startMockBackends() throws IOException {
        pharmacyServer = startServer(exchange -> {
            String path = exchange.getRequestURI().getPath();
            String query = exchange.getRequestURI().getQuery();
            String auth = exchange.getRequestHeaders().getFirst("Authorization");
            if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                pharmacyPostCount.incrementAndGet();
            } else {
                pharmacyGetCount.incrementAndGet();
            }
            int status = pharmacyStatusOverride;
            String body = "{\"service\":\"pharmacy\",\"path\":\"" + path + "\",\"query\":\"" + query + "\",\"auth\":\"" + auth + "\"}";
            sendJson(exchange, status, body);
        });

        labServer = startServer(exchange ->
                sendJson(exchange, 200, "{\"service\":\"lab\",\"path\":\"" + exchange.getRequestURI().getPath() + "\"}"));

        billingServer = startServer(exchange -> {
            if (exchange.getRequestURI().getPath().contains("unauthorized")) {
                sendJson(exchange, 401, "{\"error\":\"Unauthorized\"}");
            } else {
                sendJson(exchange, 200, "{\"service\":\"billing\",\"path\":\"" + exchange.getRequestURI().getPath() + "\"}");
            }
        });

        notificationServer = startServer(exchange ->
                sendJson(exchange, 200, "{\"service\":\"notification\",\"path\":\"" + exchange.getRequestURI().getPath() + "\"}"));
    }

    @AfterAll
    static void stopMockBackends() {
        if (pharmacyServer != null) pharmacyServer.stop(0);
        if (labServer != null) labServer.stop(0);
        if (billingServer != null) billingServer.stop(0);
        if (notificationServer != null) notificationServer.stop(0);
    }

    @DynamicPropertySource
    static void registerBackendUrls(DynamicPropertyRegistry registry) {
        registry.add("PHARMACY_SERVICE_URL", () -> "http://localhost:" + pharmacyServer.getAddress().getPort());
        registry.add("LAB_SERVICE_URL", () -> "http://localhost:" + labServer.getAddress().getPort());
        registry.add("BILLING_SERVICE_URL", () -> "http://localhost:" + billingServer.getAddress().getPort());
        registry.add("NOTIFICATION_SERVICE_URL", () -> "http://localhost:" + notificationServer.getAddress().getPort());
    }

    @Test
    void gatewayShouldRouteAllServicesPreserveAuthRetryGetOnlyAndTripCircuitBreaker() throws InterruptedException {
        String baseUrl = "http://localhost:" + gatewayPort;

        // 1. Actuator Health HTTP 200 & UP
        ResponseEntity<String> health = restTemplate.getForEntity(baseUrl + "/actuator/health", String.class);
        assertThat(health.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(health.getBody()).contains("\"status\":\"UP\"");

        // 2. Routing + StripPrefix + Query + Authorization header
        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", "Bearer test-token-123");
        ResponseEntity<String> pharmacyResp = restTemplate.exchange(
                baseUrl + "/pharmacy/api/v1/medicaments?page=1", HttpMethod.GET, new HttpEntity<>(headers), String.class);
        assertThat(pharmacyResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(pharmacyResp.getBody()).contains("/api/v1/medicaments").contains("page=1").contains("Bearer test-token-123");

        assertThat(restTemplate.getForEntity(baseUrl + "/lab/api/v1/analyses", String.class).getBody()).contains("/api/v1/analyses");
        assertThat(restTemplate.getForEntity(baseUrl + "/billing/api/v1/factures", String.class).getBody()).contains("/api/v1/factures");
        assertThat(restTemplate.getForEntity(baseUrl + "/notifications/api/v1/notifications", String.class).getBody()).contains("/api/v1/notifications");

        // 3. Preserve 401 from backend without tripping Circuit Breaker
        try {
            restTemplate.getForEntity(baseUrl + "/billing/api/v1/unauthorized", String.class);
        } catch (HttpClientErrorException ex) {
            assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        }

        // 4. Retry GET (2 retries = 3 attempts) vs No Retry POST (1 attempt)
        pharmacyStatusOverride = 503;
        pharmacyGetCount.set(0);
        try {
            restTemplate.getForEntity(baseUrl + "/pharmacy/api/v1/medicaments", String.class);
        } catch (HttpServerErrorException ex) {
            assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        }
        assertThat(pharmacyGetCount.get()).isEqualTo(3);

        pharmacyPostCount.set(0);
        try {
            restTemplate.postForEntity(baseUrl + "/pharmacy/api/v1/delivrances", "{}", String.class);
        } catch (HttpServerErrorException ex) {
            assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        }
        assertThat(pharmacyPostCount.get()).isEqualTo(1);

        // 5. Circuit Breaker CLOSED -> OPEN -> HALF_OPEN -> CLOSED
        CircuitBreaker cb = circuitBreakerRegistry.circuitBreaker("pharmacyCircuitBreaker");
        assertThat(cb.getState()).isEqualTo(CircuitBreaker.State.CLOSED);
        for (int i = 0; i < 4; i++) {
            try {
                restTemplate.postForEntity(baseUrl + "/pharmacy/api/v1/delivrances", "{}", String.class);
            } catch (HttpServerErrorException ex) {
                assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
            }
        }
        assertThat(cb.getState()).isEqualTo(CircuitBreaker.State.OPEN);

        pharmacyStatusOverride = 200;
        Thread.sleep(1200);
        ResponseEntity<String> recovered = restTemplate.getForEntity(baseUrl + "/pharmacy/api/v1/medicaments", String.class);
        assertThat(recovered.getStatusCode()).isEqualTo(HttpStatus.OK);
        ResponseEntity<String> recovered2 = restTemplate.getForEntity(baseUrl + "/pharmacy/api/v1/medicaments", String.class);
        assertThat(recovered2.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(cb.getState()).isEqualTo(CircuitBreaker.State.CLOSED);
    }

    private static HttpServer startServer(com.sun.net.httpserver.HttpHandler handler) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/", handler);
        server.start();
        return server;
    }

    private static void sendJson(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }
}
