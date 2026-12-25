package ma.upf.medicare.dashboard.model;

import java.time.LocalDate;

/**
 * Reference period for dashboard indicator calculations (reusable by F-31/F-32).
 */
public record DashboardPeriod(
        LocalDate startDate,
        LocalDate endDate
) {
    public static DashboardPeriod last30Days(LocalDate today) {
        return new DashboardPeriod(today.minusDays(29), today);
    }
}
