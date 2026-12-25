package ma.upf.medicare.patient;

import jakarta.validation.constraints.*;
import java.time.LocalDate;

public record PatientDTO(
        Long id,
        long version,
        @NotBlank @Size(max = 20) String cin,
        @NotBlank String nom,
        @NotBlank String prenom,
        @NotNull @Past LocalDate dateNaissance,
        String telephone,
        @Email String email,
        String adresse,
        String mutuelle,
        String numeroAdherent,
        boolean archive) {
}