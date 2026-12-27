package ma.upf.medicare.consultation;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

@IncompatibilitesJustifiees
public record DemandeOrdonnance(
        @NotNull Long consultationId,
        @NotEmpty List<@Valid LigneDTO> lignes,
        String justification) {

    List<String> conflits() {
        return Referentiels.incompatibilites(lignes.stream()
                .map(LigneDTO::medicament)
                .filter(m -> m != null)
                .toList());
    }
}
