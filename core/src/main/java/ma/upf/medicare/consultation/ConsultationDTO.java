package ma.upf.medicare.consultation;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ConsultationDTO(
        @NotNull Long patientId,
        @NotBlank String motif,
        String examen,
        Double temperature,
        Integer tensionSystolique,
        Integer tensionDiastolique,
        Integer pouls,
        Double poids,
        @NotBlank String codeCim10) {
}
