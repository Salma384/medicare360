package ma.upf.medicare.dashboard.service;

import jakarta.ejb.Stateless;
import jakarta.inject.Inject;
import java.time.Clock;
import java.time.Instant;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import ma.upf.medicare.dashboard.model.ConsultationsIndicatorDto;
import ma.upf.medicare.dashboard.model.DashboardPeriod;
import ma.upf.medicare.dashboard.model.DashboardSnapshotDto;
import ma.upf.medicare.dashboard.model.DiagnosticRankDto;
import ma.upf.medicare.dashboard.model.DiagnosticsTopIndicatorDto;
import ma.upf.medicare.dashboard.model.IndicatorStatus;
import ma.upf.medicare.dashboard.model.OccupancyIndicatorDto;
import ma.upf.medicare.dashboard.model.RevenueIndicatorDto;
import ma.upf.medicare.dashboard.model.StockOutIndicatorDto;
import ma.upf.medicare.dashboard.spi.AgendaOccupancyProvider;
import ma.upf.medicare.dashboard.spi.AgendaOccupancyProvider.AgendaSlotStats;
import ma.upf.medicare.dashboard.spi.BillingRevenueClient;
import ma.upf.medicare.dashboard.spi.ConsultationStatsProvider;
import ma.upf.medicare.dashboard.spi.PharmacyStockClient;

/**
 * Stateless EJB computing the 5 mandatory F-30 dashboard indicators.
 * Designed for reuse by F-31 (charts/filters) and F-32 (PDF/Excel exports).
 */
@Stateless
public class DashboardCalculatorService {

    @Inject
    private AgendaOccupancyProvider agendaOccupancyProvider;

    @Inject
    private ConsultationStatsProvider consultationStatsProvider;

    @Inject
    private BillingRevenueClient billingRevenueClient;

    @Inject
    private PharmacyStockClient pharmacyStockClient;

    private final Clock clock;

    public DashboardCalculatorService() {
        this.clock = Clock.systemUTC();
    }

    public DashboardCalculatorService(
            AgendaOccupancyProvider agendaOccupancyProvider,
            ConsultationStatsProvider consultationStatsProvider,
            BillingRevenueClient billingRevenueClient,
            PharmacyStockClient pharmacyStockClient,
            Clock clock) {
        this.agendaOccupancyProvider = agendaOccupancyProvider;
        this.consultationStatsProvider = consultationStatsProvider;
        this.billingRevenueClient = billingRevenueClient;
        this.pharmacyStockClient = pharmacyStockClient;
        this.clock = clock;
    }

    /**
     * Computes all 5 indicators independently so one unavailable dependency
     * never prevents the remaining indicators from rendering.
     */
    public DashboardSnapshotDto computeDashboard(DashboardPeriod period) {
        Instant now = clock.instant();
        return new DashboardSnapshotDto(
                period,
                now,
                calculateOccupancy(period),
                calculateConsultations(period),
                fetchRevenue(period),
                calculateTop10Diagnostics(period),
                period.scoped() ? StockOutIndicatorDto.unavailable("dashboard.status.scope") : fetchStockOuts()
        );
    }

    public OccupancyIndicatorDto calculateOccupancy(DashboardPeriod period) {
        if (period != null && (period.clinic()!=null || period.service()!=null))
            return OccupancyIndicatorDto.unavailable("dashboard.status.scope");
        if (period == null || agendaOccupancyProvider == null) {
            return OccupancyIndicatorDto.unavailable("dashboard.status.unavailable_entity");
        }
        try {
            Optional<AgendaSlotStats> opt = agendaOccupancyProvider.fetchOccupancyStats(period);
            if (opt.isEmpty()) {
                return OccupancyIndicatorDto.unavailable("dashboard.status.unavailable_entity");
            }
            AgendaSlotStats stats = opt.get();
            long safeAvailable = Math.max(0L, stats.availableSlots());
            long safeBooked = Math.max(0L, stats.bookedSlots());
            long effectiveAvailable = Math.max(0L, safeAvailable - Math.max(0L, stats.unavailableSlots()));
            long rawBooked = Math.max(0L, safeBooked - Math.max(0L, stats.cancelledSlots()));
            long effectiveBooked = Math.min(rawBooked, effectiveAvailable);
            double rate = effectiveAvailable == 0L
                    ? 0.0
                    : Math.round(((effectiveBooked * 100.0) / effectiveAvailable) * 100.0) / 100.0;
            return new OccupancyIndicatorDto(
                    IndicatorStatus.AVAILABLE,
                    effectiveBooked,
                    effectiveAvailable,
                    rate,
                    "dashboard.status.available"
            );
        } catch (Exception ex) {
            return OccupancyIndicatorDto.unavailable("dashboard.status.unavailable_entity");
        }
    }

    public ConsultationsIndicatorDto calculateConsultations(DashboardPeriod period) {
        if (period == null || consultationStatsProvider == null) {
            return ConsultationsIndicatorDto.unavailable("dashboard.status.unavailable_entity");
        }
        try {
            Optional<Map<String, Long>> opt = consultationStatsProvider.countConsultationsByStatus(period);
            if (opt.isEmpty()) {
                return ConsultationsIndicatorDto.unavailable("dashboard.status.unavailable_entity");
            }
            Map<String, Long> raw = opt.get();
            Map<String, Long> sanitized = new LinkedHashMap<>();
            long total = 0L;
            if (raw != null) {
                for (var entry : raw.entrySet()) {
                    long count = entry.getValue() == null ? 0L : Math.max(0L, entry.getValue());
                    sanitized.put(entry.getKey(), count);
                    total += count;
                }
            }
            return new ConsultationsIndicatorDto(
                    IndicatorStatus.AVAILABLE,
                    total,
                    Map.copyOf(sanitized),
                    "dashboard.status.available"
            );
        } catch (Exception ex) {
            return ConsultationsIndicatorDto.unavailable("dashboard.status.unavailable_entity");
        }
    }

    public DiagnosticsTopIndicatorDto calculateTop10Diagnostics(DashboardPeriod period) {
        if (period == null || consultationStatsProvider == null) {
            return DiagnosticsTopIndicatorDto.unavailable("dashboard.status.unavailable_entity");
        }
        try {
            Optional<List<DiagnosticRankDto>> opt = consultationStatsProvider.findTop10Diagnostics(period);
            if (opt.isEmpty()) {
                return DiagnosticsTopIndicatorDto.unavailable("dashboard.status.unavailable_entity");
            }
            List<DiagnosticRankDto> raw = opt.get();
            List<DiagnosticRankDto> top10 = raw == null
                    ? List.of()
                    : raw.stream()
                            .filter(d -> d != null && d.count() > 0)
                            .sorted(Comparator.comparingLong(DiagnosticRankDto::count).reversed())
                            .limit(10)
                            .toList();
            return new DiagnosticsTopIndicatorDto(
                    IndicatorStatus.AVAILABLE,
                    top10,
                    "dashboard.status.available"
            );
        } catch (Exception ex) {
            return DiagnosticsTopIndicatorDto.unavailable("dashboard.status.unavailable_entity");
        }
    }

    public RevenueIndicatorDto fetchRevenue(DashboardPeriod period) {
        if (period != null && period.scoped()) return RevenueIndicatorDto.unavailable("dashboard.status.scope");
        if (period == null || billingRevenueClient == null) {
            return RevenueIndicatorDto.unavailable("dashboard.status.unavailable_service");
        }
        try {
            RevenueIndicatorDto dto = billingRevenueClient.fetchRevenue(period);
            return dto != null ? dto : RevenueIndicatorDto.unavailable("dashboard.status.unavailable_service");
        } catch (Exception ex) {
            return RevenueIndicatorDto.unavailable("dashboard.status.unavailable_service");
        }
    }

    public StockOutIndicatorDto fetchStockOuts() {
        if (pharmacyStockClient == null) {
            return StockOutIndicatorDto.unavailable("dashboard.status.unavailable_service");
        }
        try {
            StockOutIndicatorDto dto = pharmacyStockClient.fetchStockOuts();
            return dto != null ? dto : StockOutIndicatorDto.unavailable("dashboard.status.unavailable_service");
        } catch (Exception ex) {
            return StockOutIndicatorDto.unavailable("dashboard.status.unavailable_service");
        }
    }
}
