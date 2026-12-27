package ma.upf.medicare.consultation;

import jakarta.annotation.security.RolesAllowed;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import jakarta.enterprise.event.Event;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;
import ma.upf.medicare.audit.Audite;
import ma.upf.medicare.security.ControleAcces;

@Stateless
@RolesAllowed("MEDECIN")
public class AnalyseService {
    @PersistenceContext
    EntityManager em;
    @EJB
    ControleAcces acces;
    @Inject
    Event<EvenementAnalyse> evenements;

    @Audite(action = "DEMANDE", entite = "DemandeAnalyse")
    public Long demander(Long consultationId, List<String> examens) {
        if (examens == null || examens.isEmpty()
                || examens.stream().anyMatch(e -> e == null || e.isBlank())) {
            throw new ConsultationException("Indiquez au moins un examen");
        }
        Consultation c = em.find(Consultation.class, consultationId);
        if (c == null) {
            throw new ConsultationException("Consultation introuvable");
        }
        acces.verifier(c.patient.getId());
        DemandeAnalyse demande = new DemandeAnalyse();
        demande.consultation = c;
        demande.examens.addAll(examens);
        em.persist(demande);
        // L'envoi vers la queue JMS du laboratoire s'abonnera à cet événement
        evenements.fire(new EvenementAnalyse(demande.id, c.patient.getId(), List.copyOf(examens)));
        return demande.id;
    }
}
