package ma.upf.medicare.dashboard.spi;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import ma.upf.medicare.dashboard.model.IndicatorStatus;
import ma.upf.medicare.dashboard.model.StockOutIndicatorDto;
import ma.upf.medicare.dashboard.model.StockOutItemDto;

/**
 * HTTP REST client calling pharmacy-service with strict connect/request timeouts.
 * Never accesses pharmacy-service database directly.
 */
@ApplicationScoped
public class RestPharmacyStockClient implements PharmacyStockClient {

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(2);
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(3);
    private static final Pattern ITEM_PATTERN = Pattern.compile(
            "\\{[^}]*\"medicationCode\"\\s*:\\s*\"([^\"]+)\"[^}]*\"medicationName\"\\s*:\\s*\"([^\"]+)\"[^}]*\"currentStock\"\\s*:\\s*([0-9]+)[^}]*\"threshold\"\\s*:\\s*([0-9]+)[^}]*\\}");

    private final HttpClient httpClient;
    private final String baseUrl;
    private final ServiceTokenProvider tokenProvider;

    @Inject
    public RestPharmacyStockClient(ServiceTokenProvider tokenProvider) {
        this(
                HttpClient.newBuilder().connectTimeout(CONNECT_TIMEOUT).build(),
                resolveBaseUrl(),
                tokenProvider
        );
    }

    public RestPharmacyStockClient(HttpClient httpClient, String baseUrl) {
        this(httpClient, baseUrl, Optional::empty);
    }

    public RestPharmacyStockClient(
            HttpClient httpClient,
            String baseUrl,
            ServiceTokenProvider tokenProvider) {
        this.httpClient = httpClient;
        this.baseUrl = baseUrl;
        this.tokenProvider = tokenProvider;
    }

    @Override
    public StockOutIndicatorDto fetchStockOuts() {
        if (baseUrl == null || baseUrl.isBlank()) {
            return StockOutIndicatorDto.unavailable("dashboard.status.unavailable_service");
        }
        try {
            String uri = baseUrl.replaceAll("/+$", "") + "/api/v1/pharmacy/stock-outs";
            HttpRequest.Builder reqBuilder = HttpRequest.newBuilder(URI.create(uri))
                    .timeout(REQUEST_TIMEOUT)
                    .header("Accept", "application/json")
                    .GET();
            var token = tokenProvider == null ? java.util.Optional.<String>empty() : tokenProvider.getAccessToken();
            if (token.isEmpty() || token.get().isBlank())
                return StockOutIndicatorDto.unavailable("dashboard.status.unavailable_service");
            reqBuilder.header("Authorization", "Bearer " + token.get());
            HttpRequest request = reqBuilder.build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200 || response.body() == null) {
                return StockOutIndicatorDto.unavailable("dashboard.status.unavailable_service");
            }
            return parseStockOuts(response.body());
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            return StockOutIndicatorDto.unavailable("dashboard.status.unavailable_service");
        } catch (Exception ex) {
            return StockOutIndicatorDto.unavailable("dashboard.status.unavailable_service");
        }
    }

    static StockOutIndicatorDto parseStockOuts(String json) {
        List<StockOutItemDto> items = new ArrayList<>();
        Matcher matcher = ITEM_PATTERN.matcher(json);
        while (matcher.find()) {
            items.add(new StockOutItemDto(
                    matcher.group(1),
                    matcher.group(2),
                    Integer.parseInt(matcher.group(3)),
                    Integer.parseInt(matcher.group(4))
            ));
        }
        return new StockOutIndicatorDto(
                IndicatorStatus.AVAILABLE,
                items.size(),
                List.copyOf(items),
                "dashboard.status.available"
        );
    }

    private static String resolveBaseUrl() {
        String prop = System.getProperty("medicare.pharmacy.url");
        return (prop != null && !prop.isBlank()) ? prop : System.getenv("PHARMACY_SERVICE_URL");
    }
}
