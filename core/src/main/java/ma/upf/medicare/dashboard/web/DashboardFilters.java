package ma.upf.medicare.dashboard.web;

import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDate;
import ma.upf.medicare.dashboard.model.DashboardPeriod;

final class DashboardFilters {
    static String value(HttpServletRequest request, String key) {
        String[] values = request.getParameterValues(key);
        if (values != null && values.length > 1) throw new IllegalArgumentException();
        String raw = request.getParameter(key);
        return raw == null || raw.isBlank() ? null : raw.strip();
    }

    private static Long id(String raw) {
        if (raw == null) return null;
        if (!raw.matches("[1-9][0-9]{0,18}")) throw new IllegalArgumentException();
        return Long.valueOf(raw);
    }

    static DashboardPeriod parse(HttpServletRequest request, String owner) {
        String from = value(request, "start"), to = value(request, "end");
        if ((from == null) != (to == null)) throw new IllegalArgumentException();
        LocalDate end = to == null ? LocalDate.now() : LocalDate.parse(to);
        LocalDate start = from == null ? end.minusDays(29) : LocalDate.parse(from);
        if (start.getYear() < 1 || end.getYear() > 9999 || end.isBefore(start)
                || end.isAfter(start.plusDays(365))) throw new IllegalArgumentException();
        String service = value(request, "service");
        if (service != null && !service.matches("[\\p{L}0-9 ._'-]{1,60}")) throw new IllegalArgumentException();
        return new DashboardPeriod(start, end, id(value(request,"clinic")), service,
                id(value(request,"doctor")), owner);
    }
}
