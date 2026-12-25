package ma.upf.medicare.teleconsultation.chat.model;

/**
 * Integration DTO describing an authorized teleconsultation session
 * linking a consultation/appointment with its physician and patient.
 */
public record TeleconsultationSessionDto(
        String consultationId,
        String rendezVousId,
        String patientId,
        String patientNom,
        String medecinId,
        String medecinNom,
        boolean active
) {
    public String resolveInterlocutorName(String viewerRole) {
        return "MEDECIN".equals(viewerRole) ? patientNom : medecinNom;
    }
}
