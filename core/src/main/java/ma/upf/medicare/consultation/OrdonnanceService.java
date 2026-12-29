package ma.upf.medicare.consultation;

import jakarta.annotation.Resource;
import jakarta.annotation.security.RolesAllowed;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import jakarta.enterprise.event.Event;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.validation.Validator;
import java.util.List;
import ma.upf.medicare.audit.Audite;
import ma.upf.medicare.security.ControleAcces;

@Stateless
@RolesAllowed("MEDECIN")
public class OrdonnanceService {
    @PersistenceContext
    EntityManager em;
    @Resource
    Validator validator;
    @EJB
    ControleAcces acces;
    @Inject
    Event<AlertePharmacien> alertes;

    @Audite(action = "PRESCRIPTION", entite = "Ordonnance")
    public Long prescrire(DemandeOrdonnance demande) {
        var erreurs = validator.validate(demande);
        if (!erreurs.isEmpty()) {
            String detail = demande.lignes() == null ? "" : String.join(" ; ", demande.conflits());
            throw new ConsultationException(
                    erreurs.iterator().next().getMessage() + " " + detail);
        }
        Consultation consultation = em.find(Consultation.class, demande.consultationId());
        if (consultation == null) {
            throw new ConsultationException("Consultation introuvable");
        }
        acces.verifier(consultation.patient.getId());
        Ordonnance o = new Ordonnance();
        o.consultation = consultation;
        for (LigneDTO dto : demande.lignes()) {
            LigneOrdonnance ligne = new LigneOrdonnance();
            ligne.medicament = dto.medicament();
            ligne.posologie = dto.posologie();
            ligne.dureeJours = dto.dureeJours();
            o.lignes.add(ligne);
        }
        List<String> conflits = demande.conflits();
        if (!conflits.isEmpty()) {
            o.justificationForcage = demande.justification();
        }
        em.persist(o);
        if (!conflits.isEmpty()) {
            alertes.fire(new AlertePharmacien(o.id, conflits, demande.justification()));
        }
        return o.id;
    }
}
