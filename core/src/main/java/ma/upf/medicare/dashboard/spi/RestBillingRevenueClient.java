package ma.upf.medicare.dashboard.spi;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import ma.upf.medicare.dashboard.model.DashboardPeriod;
import ma.upf.medicare.dashboard.model.IndicatorStatus;
import ma.upf.medicare.dashboard.model.RevenueIndicatorDto;

/**
 * HTTP REST client calling billing-service with strict connect/request timeouts.
 * Never accesses billing-service database directly.
 */
@ApplicationScoped
public class RestBillingRevenueClient implements BillingRevenueClient {

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(2);
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(3);
    private static final Pattern AMOUNT_PATTERN = Pattern.compile("\"totalAmount\"\\s*:\\s*([0-9]+(?:\\.[0-9]+)?)");
    private static final Pattern CURRENCY_PATTERN = Pattern.compile("\"currency\"\\s*:\\s*\"([A-Z]{3})\"");
    private static final Pattern BASIS_PATTERN = Pattern.compile("\"basisType\"\\s*:\\s*\"([A-Z_]+)\"");

    private final HttpClient httpClient;
    private final String baseUrl;
    private final ServiceTokenProvider tokenProvider;

    @Inject
    public RestBillingRevenueClient(ServiceTokenProvider tokenProvider) {
        this(
                HttpClient.newBuilder().connectTimeout(CONNECT_TIMEOUT).build(),
                resolveBaseUrl(),
                tokenProvider
        );
    }

    public RestBillingRevenueClient(HttpClient httpClient, String baseUrl) {
        this(httpClient, baseUrl, Optional::empty);
    }

    public RestBillingRevenueClient(
            HttpClient httpClient,
            String baseUrl,
            ServiceTokenProvider tokenProvider) {
        this.httpClient = httpClient;
        this.baseUrl = baseUrl;
        this.tokenProvider = tokenProvider;
    }

    @Override
    public RevenueIndicatorDto fetchRevenue(DashboardPeriod period) {
        if (baseUrl == null || baseUrl.isBlank() || period == null) {
            return RevenueIndicatorDto.unavailable("dashboard.status.unavailable_service");
        }
        try {
            String uri = baseUrl.replaceAll("/+$", "")
                    + "/api/v1/billing/revenue?start=" + period.startDate()
                    + "&end=" + period.endDate();
            HttpRequest.Builder reqBuilder = HttpRequest.newBuilder(URI.create(uri))
                    .timeout(REQUEST_TIMEOUT)
                    .header("Accept", "application/json")
                    .GET();
            var token = tokenProvider == null ? java.util.Optional.<String>empty() : tokenProvider.getAccessToken();
            if (token.isEmpty() || token.get().isBlank())
                return RevenueIndicatorDto.unavailable("dashboard.status.unavailable_service");
            reqBuilder.header("Authorization", "Bearer " + token.get());
            HttpRequest request = reqBuilder.build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200 || response.body() == null) {
                return RevenueIndicatorDto.unavailable("dashboard.status.unavailable_service");
            }
            return parseRevenue(response.body());
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            return RevenueIndicatorDto.unavailable("dashboard.status.unavailable_service");
        } catch (Exception ex) {
            return RevenueIndicatorDto.unavailable("dashboard.status.unavailable_service");
        }
    }

    static RevenueIndicatorDto parseRevenue(String json) {
        Matcher amountMatcher = AMOUNT_PATTERN.matcher(json);
        if (!amountMatcher.find()) {
            return RevenueIndicatorDto.unavailable("dashboard.status.unavailable_service");
        }
        BigDecimal amount = new BigDecimal(amountMatcher.group(1));
        Matcher currMatcher = CURRENCY_PATTERN.matcher(json);
        String currency = currMatcher.find() ? currMatcher.group(1) : "MAD";
        Matcher basisMatcher = BASIS_PATTERN.matcher(json);
        String basis = basisMatcher.find() ? basisMatcher.group(1) : "PAID_INVOICES";
        return new RevenueIndicatorDto(IndicatorStatus.AVAILABLE, amount, currency, basis, "dashboard.status.available");
    }

    private static String resolveBaseUrl() {
        String prop = System.getProperty("medicare.billing.url");
        return (prop != null && !prop.isBlank()) ? prop : System.getenv("BILLING_SERVICE_URL");
    }
}
