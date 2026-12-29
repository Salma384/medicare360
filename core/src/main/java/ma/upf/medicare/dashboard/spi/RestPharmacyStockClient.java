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
    private static final Pattern OBJECT_PATTERN = Pattern.compile("\\{[^{}]*+\\}");
    private static final Pattern CODE_PATTERN = Pattern.compile("\"medicationCode\"\\s*+:\\s*+\"([^\"]++)\"");
    private static final Pattern NAME_PATTERN = Pattern.compile("\"medicationName\"\\s*+:\\s*+\"([^\"]++)\"");
    private static final Pattern STOCK_PATTERN = Pattern.compile("\"currentStock\"\\s*+:\\s*+([0-9]++)");
    private static final Pattern THRESHOLD_PATTERN = Pattern.compile("\"threshold\"\\s*+:\\s*+([0-9]++)");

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
            String uri = Urls.sansSlashFinal(baseUrl) + "/api/v1/pharmacy/stock-outs";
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
        Matcher objet = OBJECT_PATTERN.matcher(json);
        while (objet.find()) {
            String bloc = objet.group();
            String code = champ(CODE_PATTERN, bloc);
            String nom = champ(NAME_PATTERN, bloc);
            String stock = champ(STOCK_PATTERN, bloc);
            String seuil = champ(THRESHOLD_PATTERN, bloc);
            if (code != null && nom != null && stock != null && seuil != null) {
                items.add(new StockOutItemDto(code, nom, Integer.parseInt(stock), Integer.parseInt(seuil)));
            }
        }
        return new StockOutIndicatorDto(
                IndicatorStatus.AVAILABLE,
                items.size(),
                List.copyOf(items),
                "dashboard.status.available"
        );
    }

    private static String champ(Pattern motif, String bloc) {
        Matcher m = motif.matcher(bloc);
        return m.find() ? m.group(1) : null;
    }

    private static String resolveBaseUrl() {
        String prop = System.getProperty("medicare.pharmacy.url");
        return (prop != null && !prop.isBlank()) ? prop : System.getenv("PHARMACY_SERVICE_URL");
    }
}
