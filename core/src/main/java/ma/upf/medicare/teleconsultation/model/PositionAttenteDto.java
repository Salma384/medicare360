package ma.upf.medicare.teleconsultation.model;

import java.time.Instant;

/**
 * Patient-safe DTO exposing only the connected patient's own queue position
 * and estimated waiting time, without any personal data of other patients.
 */
public record PositionAttenteDto(
        String rendezVousId,
        String medecinId,
        String medecinNom,
        String specialite,
        StatutTeleconsultation statut,
        int position,
        int patientsDevant,
        int tailleFile,
        long tempsAttenteEstimeMinutes,
        Instant heureArrivee,
        Instant derniereMiseAJour
) {
}
