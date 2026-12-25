package ma.upf.medicare.dashboard.model;

import java.util.List;

/**
 * Pharmacy stock-out indicator DTO fetched from pharmacy-service REST API.
 */
public record StockOutIndicatorDto(
        IndicatorStatus status,
        int totalOutOfStock,
        List<StockOutItemDto> items,
        String messageKey
) {
    public static StockOutIndicatorDto unavailable(String messageKey) {
        return new StockOutIndicatorDto(IndicatorStatus.UNAVAILABLE, 0, List.of(), messageKey);
    }

    public static StockOutIndicatorDto restricted() {
        return new StockOutIndicatorDto(IndicatorStatus.RESTRICTED, 0, List.of(), "dashboard.status.restricted");
    }
}
