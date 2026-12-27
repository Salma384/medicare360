package ma.upf.medicare.consultation;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record LigneDTO(@NotBlank String medicament, @NotBlank String posologie, @Min(1) int dureeJours) {
}
