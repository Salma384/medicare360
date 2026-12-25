package ma.upf.medicare.dashboard.model;

import java.math.BigDecimal;

/**
 * Revenue indicator DTO fetched from billing-service REST API.
 * basisType explicitly documents whether revenue reflects PAID_INVOICES or ISSUED_INVOICES.
 */
public record RevenueIndicatorDto(
        IndicatorStatus status,
        BigDecimal totalAmount,
        String currency,
        String basisType,
        String messageKey
) {
    public static RevenueIndicatorDto unavailable(String messageKey) {
        return new RevenueIndicatorDto(IndicatorStatus.UNAVAILABLE, null, "MAD", "PAID_INVOICES", messageKey);
    }

    public static RevenueIndicatorDto restricted() {
        return new RevenueIndicatorDto(IndicatorStatus.RESTRICTED, null, "MAD", "PAID_INVOICES", "dashboard.status.restricted");
    }
}
