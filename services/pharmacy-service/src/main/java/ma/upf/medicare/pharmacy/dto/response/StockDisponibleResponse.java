package ma.upf.medicare.pharmacy.dto.response;

import java.time.LocalDate;

public record StockDisponibleResponse(
    Long medicamentId,
    long stockPhysique,
    long stockDelivrable,
    Integer seuilMinimal,
    LocalDate dateReference
) {}
