package ma.upf.medicare.dashboard.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Set;
import ma.upf.medicare.dashboard.model.ConsultationsIndicatorDto;
import ma.upf.medicare.dashboard.model.DashboardPeriod;
import ma.upf.medicare.dashboard.model.DashboardSnapshotDto;
import ma.upf.medicare.dashboard.model.DiagnosticsTopIndicatorDto;
import ma.upf.medicare.dashboard.model.IndicatorStatus;
import ma.upf.medicare.dashboard.model.OccupancyIndicatorDto;
import ma.upf.medicare.dashboard.model.RevenueIndicatorDto;
import ma.upf.medicare.dashboard.model.StockOutIndicatorDto;
import org.junit.jupiter.api.Test;

class DashboardCacheServiceTest {

    private static final DashboardPeriod PERIOD = DashboardPeriod.last30Days(LocalDate.of(2026, 12, 25));

    @Test
    void cachesSnapshotWithinTtlAndRefreshesOnExpiryOrForce() {
        DashboardCalculatorService calc = mock(DashboardCalculatorService.class);
        MutableClock clock = new MutableClock(Instant.parse("2026-12-25T11:00:00Z"));
        DashboardCacheService cache = new DashboardCacheService(calc, clock, Duration.ofSeconds(60));

        when(calc.computeDashboard(PERIOD)).thenReturn(sampleSnapshot(clock.instant()));

        cache.getDashboard(PERIOD, false, Set.of("ADMIN"));
        cache.getDashboard(PERIOD, false, Set.of("ADMIN"));
        verify(calc, times(1)).computeDashboard(PERIOD);

        // Cooldown prevents excessive forced refreshes within 15s
        cache.getDashboard(PERIOD, true, Set.of("ADMIN"));
        verify(calc, times(1)).computeDashboard(PERIOD);

        clock.advance(Duration.ofSeconds(16));
        cache.getDashboard(PERIOD, true, Set.of("ADMIN"));
        verify(calc, times(2)).computeDashboard(PERIOD);

        clock.advance(Duration.ofSeconds(61));
        cache.getDashboard(PERIOD, false, Set.of("ADMIN"));
        verify(calc, times(3)).computeDashboard(PERIOD);
    }

    @Test
    void filtersIndicatorsStrictlyByRole() {
        DashboardCalculatorService calc = mock(DashboardCalculatorService.class);
        Clock clock = Clock.fixed(Instant.parse("2026-12-25T11:00:00Z"), ZoneOffset.UTC);
        DashboardCacheService cache = new DashboardCacheService(calc, clock, Duration.ofMinutes(5));
        when(calc.computeDashboard(PERIOD)).thenReturn(sampleSnapshot(clock.instant()));

        DashboardSnapshotDto medecin = cache.getDashboard(PERIOD, false, Set.of("MEDECIN"));
        assertEquals(IndicatorStatus.AVAILABLE, medecin.occupancy().status());
        assertEquals(IndicatorStatus.AVAILABLE, medecin.consultations().status());
        assertEquals(IndicatorStatus.AVAILABLE, medecin.topDiagnostics().status());
        assertEquals(IndicatorStatus.RESTRICTED, medecin.revenue().status());
        assertEquals(IndicatorStatus.RESTRICTED, medecin.stockOuts().status());

        DashboardSnapshotDto comptable = cache.getDashboard(PERIOD, false, Set.of("COMPTABLE"));
        assertEquals(IndicatorStatus.AVAILABLE, comptable.revenue().status());
        assertEquals(IndicatorStatus.RESTRICTED, comptable.occupancy().status());
        assertEquals(IndicatorStatus.RESTRICTED, comptable.stockOuts().status());

        DashboardSnapshotDto pharmacien = cache.getDashboard(PERIOD, false, Set.of("PHARMACIEN"));
        assertEquals(IndicatorStatus.AVAILABLE, pharmacien.stockOuts().status());
        assertEquals(IndicatorStatus.RESTRICTED, pharmacien.revenue().status());

        DashboardSnapshotDto patient = cache.getDashboard(PERIOD, false, Set.of("PATIENT"));
        assertEquals(IndicatorStatus.RESTRICTED, patient.occupancy().status());
        assertEquals(IndicatorStatus.RESTRICTED, patient.revenue().status());
        assertEquals(IndicatorStatus.RESTRICTED, patient.stockOuts().status());
    }

    private static DashboardSnapshotDto sampleSnapshot(Instant at) {
        return new DashboardSnapshotDto(
                PERIOD,
                at,
                new OccupancyIndicatorDto(IndicatorStatus.AVAILABLE, 10, 20, 50.0, "dashboard.status.available"),
                new ConsultationsIndicatorDto(IndicatorStatus.AVAILABLE, 15, Map.of("TERMINEE", 15L), "dashboard.status.available"),
                new RevenueIndicatorDto(IndicatorStatus.AVAILABLE, new BigDecimal("5000"), "MAD", "PAID_INVOICES", "dashboard.status.available"),
                new DiagnosticsTopIndicatorDto(IndicatorStatus.AVAILABLE, List.of(), "dashboard.status.available"),
                new StockOutIndicatorDto(IndicatorStatus.AVAILABLE, 2, List.of(), "dashboard.status.available")
        );
    }

    private static final class MutableClock extends Clock {
        private Instant current;

        private MutableClock(Instant initial) {
            this.current = initial;
        }

        private void advance(Duration d) {
            this.current = this.current.plus(d);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return current;
        }
    }
}
