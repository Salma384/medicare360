package ma.upf.medicare.dashboard.model;

import java.time.LocalDate;

/**
 * Reference period for dashboard indicator calculations (reusable by F-31/F-32).
 */
public record DashboardPeriod(
        LocalDate startDate,
        LocalDate endDate, Long clinic, String service, Long doctor, String owner
) {
    public DashboardPeriod(LocalDate start, LocalDate end) {
        this(start, end, null, null, null, null);
    }

    public boolean scoped() {
        return clinic != null || service != null || doctor != null || owner != null;
    }

    public static DashboardPeriod last30Days(LocalDate today) {
        return new DashboardPeriod(today.minusDays(29), today);
    }
}
