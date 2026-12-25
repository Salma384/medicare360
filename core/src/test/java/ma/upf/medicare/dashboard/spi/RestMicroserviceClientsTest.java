package ma.upf.medicare.dashboard.spi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;
import ma.upf.medicare.dashboard.model.DashboardPeriod;
import ma.upf.medicare.dashboard.model.IndicatorStatus;
import ma.upf.medicare.dashboard.model.RevenueIndicatorDto;
import ma.upf.medicare.dashboard.model.StockOutIndicatorDto;
import org.junit.jupiter.api.Test;

class RestMicroserviceClientsTest {

    private static final DashboardPeriod PERIOD = DashboardPeriod.last30Days(LocalDate.of(2026, 12, 25));

    @Test
    @SuppressWarnings("unchecked")
    void billingClientParsesValidJsonAndHandlesErrorsGracefully() throws Exception {
        HttpClient http = mock(HttpClient.class);
        HttpResponse<String> okResp = mock(HttpResponse.class);
        when(okResp.statusCode()).thenReturn(200);
        when(okResp.body()).thenReturn("{\"totalAmount\":45200.75,\"currency\":\"MAD\",\"basisType\":\"PAID_INVOICES\"}");
        when(http.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(okResp);

        RestBillingRevenueClient client = new RestBillingRevenueClient(http, "http://billing:8081", () -> Optional.of("svc-jwt"));
        RevenueIndicatorDto ok = client.fetchRevenue(PERIOD);
        assertEquals(IndicatorStatus.AVAILABLE, ok.status());
        assertEquals(new BigDecimal("45200.75"), ok.totalAmount());
        verify(http).send(argThat(req ->
                req.uri().getPath().equals("/api/v1/billing/revenue")
                        && "Bearer svc-jwt".equals(req.headers().firstValue("Authorization").orElse(""))),
                any(HttpResponse.BodyHandler.class));

        when(http.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenThrow(new IOException("down"));
        RevenueIndicatorDto down = client.fetchRevenue(PERIOD);
        assertEquals(IndicatorStatus.UNAVAILABLE, down.status());

        RestBillingRevenueClient unconfigured = new RestBillingRevenueClient(http, "");
        assertEquals(IndicatorStatus.UNAVAILABLE, unconfigured.fetchRevenue(PERIOD).status());
    }

    @Test
    @SuppressWarnings("unchecked")
    void pharmacyClientParsesStockOutsAndHandlesHttp500() throws Exception {
        HttpClient http = mock(HttpClient.class);
        HttpResponse<String> okResp = mock(HttpResponse.class);
        when(okResp.statusCode()).thenReturn(200);
        when(okResp.body()).thenReturn("[{\"medicationCode\":\"AMOX-500\",\"medicationName\":\"Amoxicilline\",\"currentStock\":0,\"threshold\":50}]");
        when(http.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(okResp);

        RestPharmacyStockClient client = new RestPharmacyStockClient(http, "http://pharmacy:8082", () -> Optional.of("svc-jwt"));
        StockOutIndicatorDto ok = client.fetchStockOuts();
        assertEquals(IndicatorStatus.AVAILABLE, ok.status());
        assertEquals(1, ok.totalOutOfStock());
        assertEquals("AMOX-500", ok.items().get(0).medicationCode());
        verify(http).send(argThat(req ->
                req.uri().getPath().equals("/api/v1/pharmacy/stock-outs")
                        && "Bearer svc-jwt".equals(req.headers().firstValue("Authorization").orElse(""))),
                any(HttpResponse.BodyHandler.class));

        HttpResponse<String> errResp = mock(HttpResponse.class);
        when(errResp.statusCode()).thenReturn(503);
        when(http.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(errResp);
        assertEquals(IndicatorStatus.UNAVAILABLE, client.fetchStockOuts().status());
    }

    @Test
    @SuppressWarnings("unchecked")
    void keycloakServiceTokenProviderFetchesAndCachesToken() throws Exception {
        HttpClient http = mock(HttpClient.class);
        HttpResponse<String> tokenResp = mock(HttpResponse.class);
        when(tokenResp.statusCode()).thenReturn(200);
        when(tokenResp.body()).thenReturn("{\"access_token\":\"tok-123\",\"expires_in\":300}");
        when(http.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(tokenResp);

        KeycloakServiceTokenProvider provider = new KeycloakServiceTokenProvider(
                http, "http://keycloak:8080/realms/medicare", "secret",
                Clock.fixed(Instant.parse("2026-12-25T11:30:00Z"), ZoneOffset.UTC));

        assertEquals(Optional.of("tok-123"), provider.getAccessToken());
        assertTrue(provider.getAccessToken().isPresent());
        verify(http, org.mockito.Mockito.times(1)).send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class));
    }
}
