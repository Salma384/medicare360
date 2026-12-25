package ma.upf.medicare.dashboard.model;

/**
 * Medication out-of-stock item DTO returned by pharmacy-service.
 */
public record StockOutItemDto(
        String medicationCode,
        String medicationName,
        int currentStock,
        int threshold
) {
}
