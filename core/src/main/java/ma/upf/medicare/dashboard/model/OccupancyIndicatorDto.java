package ma.upf.medicare.dashboard.model;

/**
 * Agenda occupancy rate indicator DTO.
 */
public record OccupancyIndicatorDto(
        IndicatorStatus status,
        long bookedSlots,
        long availableSlots,
        double occupancyRatePercent,
        String messageKey
) {
    public static OccupancyIndicatorDto unavailable(String messageKey) {
        return new OccupancyIndicatorDto(IndicatorStatus.UNAVAILABLE, 0L, 0L, 0.0, messageKey);
    }

    public static OccupancyIndicatorDto restricted() {
        return new OccupancyIndicatorDto(IndicatorStatus.RESTRICTED, 0L, 0L, 0.0, "dashboard.status.restricted");
    }
}
