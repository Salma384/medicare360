package ma.upf.medicare.patient;

import java.time.LocalDate;

public record RechercheDTO(String nom, String cin, LocalDate dateNaissance,
        Long medecinId, String pathologie) {
}