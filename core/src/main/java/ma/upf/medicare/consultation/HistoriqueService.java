package ma.upf.medicare.consultation;

import jakarta.annotation.security.RolesAllowed;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import ma.upf.medicare.audit.Audite;
import ma.upf.medicare.patient.Patient;
import ma.upf.medicare.security.ControleAcces;

@Stateless
@RolesAllowed({"MEDECIN", "INFIRMIER"})
public class HistoriqueService {
    @PersistenceContext
    EntityManager em;
    @EJB
    ControleAcces acces;

    @Audite(action = "LECTURE", entite = "Historique")
    public List<EntreeHistorique> consulter(Long patientId) {
        acces.verifier(patientId);
        List<EntreeHistorique> entrees = new ArrayList<>();
        for (Consultation c : duPatient(Consultation.class,
                "SELECT c FROM Consultation c WHERE c.patient.id = :id", patientId)) {
            entrees.add(new EntreeHistorique(c.date.toLocalDate(), "Consultation",
                    c.motif + " (" + c.codeCim10 + ")", null));
        }
        for (Ordonnance o : duPatient(Ordonnance.class,
                "SELECT o FROM Ordonnance o WHERE o.consultation.patient.id = :id", patientId)) {
            entrees.add(new EntreeHistorique(o.consultation.date.toLocalDate(), "Prescription",
                    String.join(", ", o.lignes.stream().map(l -> l.medicament).toList()), o.id));
        }
        for (DemandeAnalyse d : duPatient(DemandeAnalyse.class,
                "SELECT d FROM DemandeAnalyse d WHERE d.consultation.patient.id = :id", patientId)) {
            entrees.add(new EntreeHistorique(d.consultation.date.toLocalDate(), "Analyses",
                    String.join(", ", d.examens) + " - " + d.statut, null));
        }
        for (Hospitalisation h : duPatient(Hospitalisation.class,
                "SELECT h FROM Hospitalisation h WHERE h.patient.id = :id", patientId)) {
            entrees.add(new EntreeHistorique(h.dateEntree, "Hospitalisation", h.motif, null));
        }
        entrees.sort(Comparator.comparing(EntreeHistorique::getDate).reversed());
        return entrees;
    }

    @RolesAllowed("MEDECIN")
    @Audite(action = "CREATION", entite = "Hospitalisation")
    public void hospitaliser(Long patientId, LocalDate entree, LocalDate sortie, String motif) {
        acces.verifier(patientId);
        Patient p = em.find(Patient.class, patientId);
        if (p == null || entree == null || (sortie != null && sortie.isBefore(entree))) {
            throw new ConsultationException("Hospitalisation invalide");
        }
        Hospitalisation h = new Hospitalisation();
        h.patient = p;
        h.dateEntree = entree;
        h.dateSortie = sortie;
        h.motif = motif;
        em.persist(h);
    }

    private <T> List<T> duPatient(Class<T> type, String requete, Long patientId) {
        return em.createQuery(requete, type).setParameter("id", patientId).getResultList();
    }
}
