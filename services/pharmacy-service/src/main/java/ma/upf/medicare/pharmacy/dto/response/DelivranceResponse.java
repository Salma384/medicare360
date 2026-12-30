package ma.upf.medicare.pharmacy.dto.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record DelivranceResponse(
    Long id,
    String referenceOrdonnance,
    String cleIdempotence,
    String patientId,
    String pharmacienId,
    Instant dateDelivrance,
    BigDecimal montantTotal,
    List<LigneDelivranceResponse> lignes
) {}
