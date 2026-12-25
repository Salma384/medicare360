package ma.upf.medicare.teleconsultation.model;

import java.time.Instant;

/**
 * Internal immutable entry stored in a doctor's virtual waiting room queue.
 */
public record EntreeFileAttente(
        String rendezVousId,
        String patientId,
        String medecinId,
        String medecinNom,
        String specialite,
        Instant heurePrevue,
        Instant heureArrivee,
        long numeroOrdre,
        StatutTeleconsultation statut
) {
    public EntreeFileAttente withStatut(StatutTeleconsultation nouveauStatut) {
        return new EntreeFileAttente(
                rendezVousId,
                patientId,
                medecinId,
                medecinNom,
                specialite,
                heurePrevue,
                heureArrivee,
                numeroOrdre,
                nouveauStatut
        );
    }
}
