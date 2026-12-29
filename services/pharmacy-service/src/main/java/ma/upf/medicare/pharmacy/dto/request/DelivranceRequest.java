package ma.upf.medicare.pharmacy.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DelivranceRequest(
    @NotBlank(message = "La référence d'ordonnance est obligatoire.")
    @Size(max = 100, message = "La référence d'ordonnance ne peut pas dépasser 100 caractères.")
    String referenceOrdonnance
) {}
