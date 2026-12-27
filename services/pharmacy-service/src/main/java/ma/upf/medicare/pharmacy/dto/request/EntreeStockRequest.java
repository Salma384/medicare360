package ma.upf.medicare.pharmacy.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record EntreeStockRequest(
    @NotNull(message = "La quantité d'entrée est obligatoire.")
    @Min(value = 1, message = "La quantité d'entrée doit être strictement positive.")
    Integer quantite,

    @NotBlank(message = "Le motif est obligatoire.")
    @Size(max = 255, message = "Le motif ne peut pas dépasser 255 caractères.")
    String motif
) {}
