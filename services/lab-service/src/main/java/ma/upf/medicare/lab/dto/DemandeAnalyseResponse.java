package ma.upf.medicare.lab.dto;

import ma.upf.medicare.lab.entity.DemandeAnalyse;
import ma.upf.medicare.lab.enums.StatutAnalyse;
import java.time.Instant;
import java.util.List;

public record DemandeAnalyseResponse(
    Long id,
    String referenceDemande,
    String referencePatient,
    String referenceMedecin,
    String referenceConsultation,
    StatutAnalyse statut,
    Instant dateDemande,
    List<ResultatAnalyseResponse> resultats
) {
    public static DemandeAnalyseResponse from(DemandeAnalyse d) {
        return new DemandeAnalyseResponse(
            d.getId(),
            d.getReferenceDemande(),
            d.getReferencePatient(),
            d.getReferenceMedecin(),
            d.getReferenceConsultation(),
            d.getStatut(),
            d.getDateDemande(),
            d.getResultats().stream().map(ResultatAnalyseResponse::from).toList()
        );
    }
}
