package ma.upf.medicare.pharmacy.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

@Schema(name = "LotRequest", description = "Données de création ou mise à jour d’un lot F-15")
public record LotRequest(
    @Schema(description = "Numéro unique pour ce médicament", example = "LOT-001", maxLength = 255)
    @NotBlank(message = "Le numéro de lot est obligatoire.")
    @Size(max = 255, message = "Le numéro de lot ne doit pas dépasser 255 caractères.")
    String numeroLot,

    @Schema(description = "Date d’expiration ISO; les dates passées restent valides dans le catalogue", type = "string", format = "date", example = "2028-06-30")
    @NotNull(message = "La date d'expiration est obligatoire.")
    LocalDate dateExpiration,

    @Schema(description = "Quantité physique; zéro est accepté", minimum = "0", example = "12")
    @NotNull(message = "La quantité est obligatoire.")
    @PositiveOrZero(message = "La quantité doit être positive ou nulle.")
    Integer quantite
) {
}
