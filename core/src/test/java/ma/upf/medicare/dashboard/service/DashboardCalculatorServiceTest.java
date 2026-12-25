package ma.upf.medicare.dashboard.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.IntStream;
import ma.upf.medicare.dashboard.model.DashboardPeriod;
import ma.upf.medicare.dashboard.model.DashboardSnapshotDto;
import ma.upf.medicare.dashboard.model.DiagnosticRankDto;
import ma.upf.medicare.dashboard.model.IndicatorStatus;
import ma.upf.medicare.dashboard.model.OccupancyIndicatorDto;
import ma.upf.medicare.dashboard.model.RevenueIndicatorDto;
import ma.upf.medicare.dashboard.model.StockOutIndicatorDto;
import ma.upf.medicare.dashboard.model.StockOutItemDto;
import ma.upf.medicare.dashboard.spi.AgendaOccupancyProvider;
import ma.upf.medicare.dashboard.spi.AgendaOccupancyProvider.AgendaSlotStats;
import ma.upf.medicare.dashboard.spi.BillingRevenueClient;
import ma.upf.medicare.dashboard.spi.ConsultationStatsProvider;
import ma.upf.medicare.dashboard.spi.PharmacyStockClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DashboardCalculatorServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-25T11:30:00Z");
    private static final DashboardPeriod PERIOD = DashboardPeriod.last30Days(LocalDate.of(2026, 12, 25));

    private AgendaOccupancyProvider agendaProvider;
    private ConsultationStatsProvider consultationProvider;
    private BillingRevenueClient billingClient;
    private PharmacyStockClient pharmacyClient;
    private DashboardCalculatorService calculator;

    @BeforeEach
    void setUp() {
        agendaProvider = mock(AgendaOccupancyProvider.class);
        consultationProvider = mock(ConsultationStatsProvider.class);
        billingClient = mock(BillingRevenueClient.class);
        pharmacyClient = mock(PharmacyStockClient.class);
        calculator = new DashboardCalculatorService(
                agendaProvider,
                consultationProvider,
                billingClient,
                pharmacyClient,
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void calculatesOccupancyHandlingCancellationsUnavailabilitiesAndZeroSlots() {
        when(agendaProvider.fetchOccupancyStats(PERIOD))
                .thenReturn(Optional.of(new AgendaSlotStats(80, 120, 10, 20)));

        OccupancyIndicatorDto occ = calculator.calculateOccupancy(PERIOD);
        // effectiveAvailable = 120 - 20 = 100; effectiveBooked = 80 - 10 = 70 => 70.0%
        assertEquals(IndicatorStatus.AVAILABLE, occ.status());
        assertEquals(70L, occ.bookedSlots());
        assertEquals(100L, occ.availableSlots());
        assertEquals(70.0, occ.occupancyRatePercent());

        when(agendaProvider.fetchOccupancyStats(PERIOD))
                .thenReturn(Optional.of(new AgendaSlotStats(0, 10, 0, 10)));
        OccupancyIndicatorDto zero = calculator.calculateOccupancy(PERIOD);
        assertEquals(0.0, zero.occupancyRatePercent());

        when(agendaProvider.fetchOccupancyStats(PERIOD))
                .thenReturn(Optional.of(new AgendaSlotStats(-5, -2, 0, 0)));
        OccupancyIndicatorDto negative = calculator.calculateOccupancy(PERIOD);
        assertEquals(0L, negative.bookedSlots());
        assertEquals(0L, negative.availableSlots());
        assertEquals(0.0, negative.occupancyRatePercent());
    }

    @Test
    void calculatesConsultationsAndTop10DiagnosticsSortedAndLimited() {
        when(consultationProvider.countConsultationsByStatus(PERIOD))
                .thenReturn(Optional.of(Map.of("TERMINEE", 42L, "EN_COURS", 3L)));
        List<DiagnosticRankDto> twelve = IntStream.rangeClosed(1, 12)
                .mapToObj(i -> new DiagnosticRankDto("J" + i, "Diag " + i, i * 2L))
                .toList();
        when(consultationProvider.findTop10Diagnostics(PERIOD)).thenReturn(Optional.of(twelve));

        var consultations = calculator.calculateConsultations(PERIOD);
        assertEquals(IndicatorStatus.AVAILABLE, consultations.status());
        assertEquals(45L, consultations.totalConsultations());

        var diagnostics = calculator.calculateTop10Diagnostics(PERIOD);
        assertEquals(IndicatorStatus.AVAILABLE, diagnostics.status());
        assertEquals(10, diagnostics.top10().size());
        assertEquals("J12", diagnostics.top10().get(0).cim10Code());
        assertEquals(24L, diagnostics.top10().get(0).count());
    }

    @Test
    void isolatesMicroserviceFailuresSoOtherIndicatorsStillDisplay() {
        when(agendaProvider.fetchOccupancyStats(PERIOD))
                .thenReturn(Optional.of(new AgendaSlotStats(50, 100, 0, 0)));
        when(consultationProvider.countConsultationsByStatus(PERIOD)).thenReturn(Optional.empty());
        when(consultationProvider.findTop10Diagnostics(PERIOD)).thenReturn(Optional.empty());
        when(billingClient.fetchRevenue(PERIOD)).thenThrow(new RuntimeException("Timeout"));
        when(pharmacyClient.fetchStockOuts()).thenReturn(new StockOutIndicatorDto(
                IndicatorStatus.AVAILABLE, 1,
                List.of(new StockOutItemDto("MED-01", "Paracétamol", 0, 20)),
                "dashboard.status.available"));

        DashboardSnapshotDto snapshot = calculator.computeDashboard(PERIOD);

        assertEquals(IndicatorStatus.AVAILABLE, snapshot.occupancy().status());
        assertEquals(IndicatorStatus.UNAVAILABLE, snapshot.consultations().status());
        assertEquals(IndicatorStatus.UNAVAILABLE, snapshot.revenue().status());
        assertEquals(IndicatorStatus.UNAVAILABLE, snapshot.topDiagnostics().status());
        assertEquals(IndicatorStatus.AVAILABLE, snapshot.stockOuts().status());
        assertEquals(1, snapshot.stockOuts().totalOutOfStock());
    }

    @Test
    void propagatesAvailableRevenueFromBillingClient() {
        when(billingClient.fetchRevenue(PERIOD)).thenReturn(new RevenueIndicatorDto(
                IndicatorStatus.AVAILABLE, new BigDecimal("125000.50"), "MAD", "PAID_INVOICES", "dashboard.status.available"));

        RevenueIndicatorDto rev = calculator.fetchRevenue(PERIOD);
        assertEquals(IndicatorStatus.AVAILABLE, rev.status());
        assertEquals(new BigDecimal("125000.50"), rev.totalAmount());
        assertTrue("PAID_INVOICES".equals(rev.basisType()));
    }
}
