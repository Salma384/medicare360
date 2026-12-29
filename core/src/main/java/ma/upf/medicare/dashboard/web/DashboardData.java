package ma.upf.medicare.dashboard.web;

import java.util.*;
import ma.upf.medicare.dashboard.model.*;

final class DashboardData {
    // Explicit public projection. Never serialize the internal principal/cache key.
    static Map<String,Object> of(DashboardSnapshotDto s) {
        Map<String,Object> data = new LinkedHashMap<>();
        data.put("generatedAt", s.generatedAt().toString());
        var o = s.occupancy();
        if (o.status() == IndicatorStatus.AVAILABLE)
            data.put("occupancy", Map.of("rate", o.occupancyRatePercent(), "booked", o.bookedSlots(), "total", o.availableSlots()));
        var c = s.consultations();
        if (c.status() == IndicatorStatus.AVAILABLE)
            data.put("consultations", c.countByStatus());
        if (s.topDiagnostics().status() == IndicatorStatus.AVAILABLE)
            data.put("diagnostics", s.topDiagnostics().top10().stream().map(r ->
                    Map.of("label", r.cim10Code()+" "+r.label(), "count", r.count())).toList());
        if (s.revenue().status() == IndicatorStatus.AVAILABLE)
            data.put("revenue", Map.of("amount", s.revenue().totalAmount(), "currency", s.revenue().currency()));
        if (s.stockOuts().status() == IndicatorStatus.AVAILABLE)
            data.put("stock", s.stockOuts().totalOutOfStock());
        return data;
    }
}
