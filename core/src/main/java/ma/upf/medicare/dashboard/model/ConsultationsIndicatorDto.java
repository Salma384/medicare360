package ma.upf.medicare.dashboard.model;

import java.util.Map;

/**
 * Consultations count indicator DTO broken down by business status.
 */
public record ConsultationsIndicatorDto(
        IndicatorStatus status,
        long totalConsultations,
        Map<String, Long> countByStatus,
        String messageKey
) {
    public static ConsultationsIndicatorDto unavailable(String messageKey) {
        return new ConsultationsIndicatorDto(IndicatorStatus.UNAVAILABLE, 0L, Map.of(), messageKey);
    }

    public static ConsultationsIndicatorDto restricted() {
        return new ConsultationsIndicatorDto(IndicatorStatus.RESTRICTED, 0L, Map.of(), "dashboard.status.restricted");
    }
}
