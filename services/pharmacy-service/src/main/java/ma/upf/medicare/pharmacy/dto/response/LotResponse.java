package ma.upf.medicare.pharmacy.dto.response;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDate;

public record LotResponse(
    Long id,
    String numeroLot,
    @JsonFormat(pattern = "yyyy-MM-dd")
    LocalDate dateExpiration,
    Integer quantite,
    Long medicamentId
) {
}
