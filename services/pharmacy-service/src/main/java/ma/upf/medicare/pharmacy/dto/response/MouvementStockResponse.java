package ma.upf.medicare.pharmacy.dto.response;

import ma.upf.medicare.pharmacy.enums.TypeMouvement;
import java.time.Instant;

public record MouvementStockResponse(
    Long id,
    Long medicamentId,
    String medicamentCode,
    Long lotId,
    String numeroLot,
    TypeMouvement type,
    Integer quantite,
    Integer quantiteAvant,
    Integer quantiteApres,
    String motif,
    String referenceOperation,
    String referenceDelivrance,
    String acteurId,
    Instant dateMouvement
) {}
