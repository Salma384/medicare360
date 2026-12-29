package ma.upf.medicare.lab.messaging;

import ma.upf.medicare.lab.service.AnalyseService;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.stereotype.Component;

@Component
public class DemandeAnalyseListener {

    private final AnalyseService analyseService;

    public DemandeAnalyseListener(AnalyseService analyseService) {
        this.analyseService = analyseService;
    }

    @JmsListener(destination = "${lab.jms.demandes-queue:lab.demandes}")
    public void onDemandeAnalyse(DemandeAnalyseEvent event) {
        if (event == null || event.referenceDemande() == null || event.referenceDemande().isBlank()) {
            throw new IllegalArgumentException("Demande d'analyse invalide");
        }
        analyseService.recevoirDemande(
            event.referenceDemande(),
            event.referencePatient(),
            event.referenceMedecin(),
            event.referenceConsultation()
        );
    }

    public record DemandeAnalyseEvent(
        String eventId,
        String referenceDemande,
        String referencePatient,
        String referenceMedecin,
        String referenceConsultation
    ) {}
}
