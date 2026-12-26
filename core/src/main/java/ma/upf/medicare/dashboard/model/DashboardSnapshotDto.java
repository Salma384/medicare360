package ma.upf.medicare.dashboard.model;

import java.time.Instant;

/**
 * Aggregated F-30 dashboard snapshot containing all 5 mandatory indicators.
 */
public record DashboardSnapshotDto(
        DashboardPeriod period,
        Instant generatedAt,
        OccupancyIndicatorDto occupancy,
        ConsultationsIndicatorDto consultations,
        RevenueIndicatorDto revenue,
        DiagnosticsTopIndicatorDto topDiagnostics,
        StockOutIndicatorDto stockOuts
) {
}
