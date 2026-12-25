package ma.upf.medicare.dashboard.spi;

import jakarta.enterprise.context.ApplicationScoped;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Obtains and caches a short-lived Keycloak service-account access token
 * using OIDC_ISSUER and SERVICE_CLIENT_SECRET (client_credentials grant).
 */
@ApplicationScoped
public class KeycloakServiceTokenProvider implements ServiceTokenProvider {

    private static final String CLIENT_ID = "medicare-service";
    private static final Duration TIMEOUT = Duration.ofSeconds(2);
    private static final Pattern TOKEN_PATTERN = Pattern.compile("\"access_token\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern EXPIRES_PATTERN = Pattern.compile("\"expires_in\"\\s*:\\s*([0-9]+)");

    private final HttpClient httpClient;
    private final String issuer;
    private final String clientSecret;
    private final Clock clock;

    private volatile String cachedToken;
    private volatile Instant expiresAt = Instant.EPOCH;

    public KeycloakServiceTokenProvider() {
        this(
                HttpClient.newBuilder().connectTimeout(TIMEOUT).build(),
                System.getenv("OIDC_ISSUER"),
                System.getenv("SERVICE_CLIENT_SECRET"),
                Clock.systemUTC()
        );
    }

    public KeycloakServiceTokenProvider(
            HttpClient httpClient,
            String issuer,
            String clientSecret,
            Clock clock) {
        this.httpClient = httpClient;
        this.issuer = issuer;
        this.clientSecret = clientSecret;
        this.clock = clock;
    }

    @Override
    public Optional<String> getAccessToken() {
        if (issuer == null || issuer.isBlank() || clientSecret == null || clientSecret.isBlank()) {
            return Optional.empty();
        }
        Instant now = clock.instant();
        if (cachedToken != null && expiresAt.isAfter(now.plusSeconds(10))) {
            return Optional.of(cachedToken);
        }
        synchronized (this) {
            now = clock.instant();
            if (cachedToken != null && expiresAt.isAfter(now.plusSeconds(10))) {
                return Optional.of(cachedToken);
            }
            return fetchToken(now);
        }
    }

    private Optional<String> fetchToken(Instant now) {
        try {
            String tokenUrl = issuer.replaceAll("/+$", "") + "/protocol/openid-connect/token";
            String form = "grant_type=client_credentials"
                    + "&client_id=" + URLEncoder.encode(CLIENT_ID, StandardCharsets.UTF_8)
                    + "&client_secret=" + URLEncoder.encode(clientSecret, StandardCharsets.UTF_8);
            HttpRequest request = HttpRequest.newBuilder(URI.create(tokenUrl))
                    .timeout(TIMEOUT)
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(form))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200 || response.body() == null) {
                return Optional.empty();
            }
            Matcher tokenMatcher = TOKEN_PATTERN.matcher(response.body());
            if (!tokenMatcher.find()) {
                return Optional.empty();
            }
            String token = tokenMatcher.group(1);
            Matcher expMatcher = EXPIRES_PATTERN.matcher(response.body());
            long ttlSec = expMatcher.find() ? Long.parseLong(expMatcher.group(1)) : 60L;
            this.cachedToken = token;
            this.expiresAt = now.plusSeconds(Math.max(15L, ttlSec));
            return Optional.of(token);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            return Optional.empty();
        } catch (Exception ex) {
            return Optional.empty();
        }
    }
}
