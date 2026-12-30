package ma.upf.medicare.pharmacy.dto.response;

import java.math.BigDecimal;
import java.util.List;

public record LigneDelivranceResponse(
    Long id,
    Long medicamentId,
    String medicamentCode,
    String medicamentNom,
    Integer quantitePrescrite,
    Integer quantiteDelivree,
    BigDecimal prixUnitaire,
    BigDecimal sousTotal,
    List<AllocationLotResponse> allocations
) {}
