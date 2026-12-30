package ma.upf.medicare.pharmacy.dto.response;

import java.math.BigDecimal;

public record MedicamentResponse(
    Long id,
    String code,
    String nom,
    String dosage,
    String forme,
    BigDecimal prixUnitaire,
    Integer seuilAlerte,
    Long stockTotal
) {
}
