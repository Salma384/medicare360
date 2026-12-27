package ma.upf.medicare.pharmacy.dto.response;

import java.time.LocalDate;

public record AllocationLotResponse(
    Long id,
    Long lotId,
    String numeroLot,
    LocalDate dateExpiration,
    Integer quantiteAllouee
) {}
