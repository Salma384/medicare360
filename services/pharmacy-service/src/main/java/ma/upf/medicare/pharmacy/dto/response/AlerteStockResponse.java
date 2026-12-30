package ma.upf.medicare.pharmacy.dto.response;

import ma.upf.medicare.pharmacy.enums.StatutAlerte;
import ma.upf.medicare.pharmacy.enums.TypeAlerte;
import java.time.Instant;
import java.time.LocalDate;

public record AlerteStockResponse(
    Long id,
    TypeAlerte type,
    StatutAlerte statut,
    Long medicamentId,
    String medicamentCode,
    String medicamentNom,
    Long lotId,
    String numeroLot,
    Long stockConstate,
    Integer seuil,
    String message,
    LocalDate dateExpirationLot,
    Instant dateCreation,
    Instant datePriseEnCompte,
    Instant dateResolution
) {}
