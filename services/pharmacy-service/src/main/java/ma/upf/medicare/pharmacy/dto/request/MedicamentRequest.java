package ma.upf.medicare.pharmacy.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

@Schema(name = "MedicamentRequest", description = "Données de création ou mise à jour d’un médicament F-15")
public record MedicamentRequest(
    @Schema(description = "Code de catalogue unique", example = "MED-001", maxLength = 255)
    @NotBlank(message = "Le code du médicament est obligatoire.")
    @Size(max = 255, message = "Le code du médicament ne doit pas dépasser 255 caractères.")
    String code,

    @Schema(description = "Nom du médicament", example = "Paracétamol", maxLength = 255)
    @NotBlank(message = "Le nom du médicament est obligatoire.")
    @Size(max = 255, message = "Le nom du médicament ne doit pas dépasser 255 caractères.")
    String nom,

    @Schema(description = "Dosage", example = "500 mg", maxLength = 255)
    @NotBlank(message = "Le dosage du médicament est obligatoire.")
    @Size(max = 255, message = "Le dosage du médicament ne doit pas dépasser 255 caractères.")
    String dosage,

    @Schema(description = "Forme pharmaceutique", example = "Comprimé", maxLength = 255)
    @NotBlank(message = "La forme du médicament est obligatoire.")
    @Size(max = 255, message = "La forme du médicament ne doit pas dépasser 255 caractères.")
    String forme,

    @Schema(description = "Prix unitaire décimal, positif ou nul", minimum = "0", example = "15.00")
    @NotNull(message = "Le prix unitaire est obligatoire.")
    @PositiveOrZero(message = "Le prix unitaire doit être positif ou nul.")
    @Digits(integer = 8, fraction = 2, message = "Le prix unitaire doit comporter au maximum 8 chiffres avant la virgule et 2 après.")
    BigDecimal prixUnitaire,

    @Schema(description = "Seuil d’alerte positif ou nul (la génération d’alertes relève de F-17)", minimum = "0", example = "10")
    @NotNull(message = "Le seuil d'alerte est obligatoire.")
    @PositiveOrZero(message = "Le seuil d'alerte doit être positif ou nul.")
    Integer seuilAlerte
) {
}
