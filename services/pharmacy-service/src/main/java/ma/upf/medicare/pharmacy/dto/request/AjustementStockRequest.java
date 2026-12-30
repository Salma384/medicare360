package ma.upf.medicare.pharmacy.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AjustementStockRequest(
    @NotNull(message = "La nouvelle quantité est obligatoire.")
    @Min(value = 0, message = "La nouvelle quantité ne peut pas être négative.")
    Integer nouvelleQuantite,

    @NotBlank(message = "Le motif est obligatoire.")
    @Size(max = 255, message = "Le motif ne peut pas dépasser 255 caractères.")
    String motif
) {}
