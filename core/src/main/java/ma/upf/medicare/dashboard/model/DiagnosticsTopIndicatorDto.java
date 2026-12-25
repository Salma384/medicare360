package ma.upf.medicare.dashboard.model;

import java.util.List;

/**
 * Top 10 CIM-10 diagnostics indicator DTO (aggregated statistics only, no PII).
 */
public record DiagnosticsTopIndicatorDto(
        IndicatorStatus status,
        List<DiagnosticRankDto> top10,
        String messageKey
) {
    public static DiagnosticsTopIndicatorDto unavailable(String messageKey) {
        return new DiagnosticsTopIndicatorDto(IndicatorStatus.UNAVAILABLE, List.of(), messageKey);
    }

    public static DiagnosticsTopIndicatorDto restricted() {
        return new DiagnosticsTopIndicatorDto(IndicatorStatus.RESTRICTED, List.of(), "dashboard.status.restricted");
    }
}
