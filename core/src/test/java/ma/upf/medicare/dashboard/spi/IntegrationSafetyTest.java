package ma.upf.medicare.dashboard.spi;

import java.net.http.HttpClient;
import java.time.LocalDate;
import jakarta.persistence.*;
import ma.upf.medicare.dashboard.model.*;
import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;

class IntegrationSafetyTest {
    @Test void noAnonymousFallback() {
        var http = mock(HttpClient.class);
        var period = DashboardPeriod.last30Days(LocalDate.now());
        var billing = new RestBillingRevenueClient(http,"http://billing");
        var stock = new RestPharmacyStockClient(http,"http://pharmacy");
        assertEquals(IndicatorStatus.UNAVAILABLE,billing.fetchRevenue(period).status());
        assertEquals(IndicatorStatus.UNAVAILABLE,stock.fetchStockOuts().status());
        verifyNoInteractions(http);
    }

    @Test @SuppressWarnings("unchecked")
    void bindsDoctorAndPrincipalAndRejectsUnsupportedScopes() {
        var source = new DefaultAgendaOccupancyProvider();
        source.em = mock(EntityManager.class);
        LocalDate today = LocalDate.now();
        assertTrue(source.fetchOccupancyStats(new DashboardPeriod(today,today,3L,null,null,null)).isEmpty());
        verifyNoInteractions(source.em);
        TypedQuery<Object[]> query = mock(TypedQuery.class,RETURNS_SELF);
        when(source.em.createQuery(anyString(),eq(Object[].class))).thenReturn(query);
        when(query.getSingleResult()).thenReturn(new Object[]{6L,2L});
        var stats=source.fetchOccupancyStats(new DashboardPeriod(today,today,null,null,7L,"doc")).orElseThrow();
        assertEquals(6,stats.availableSlots());
        assertEquals(2,stats.bookedSlots());
        verify(query).setParameter("owner","doc");
        verify(query).setParameter("doctor",7L);
        verify(query).setParameter("until",today.plusDays(1).atStartOfDay());
    }
}
