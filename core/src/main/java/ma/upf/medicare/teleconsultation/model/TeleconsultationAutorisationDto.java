package ma.upf.medicare.teleconsultation.model;

import java.time.Instant;

/**
 * Integration DTO representing an authorized teleconsultation appointment
 * supplied by module E1 (appointments/medical core).
 */
public record TeleconsultationAutorisationDto(
        String rendezVousId,
        String patientId,
        String medecinId,
        String medecinNom,
        String specialite,
        Instant heurePrevue,
        boolean teleconsultation,
        boolean annule
) {
}
