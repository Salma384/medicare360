package ma.upf.medicare.agenda;

import jakarta.annotation.Resource;
import jakarta.annotation.security.RolesAllowed;
import jakarta.ejb.SessionContext;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** Lectures nécessaires à la page des rendez-vous. */
@Stateless
@RolesAllowed({"ADMIN", "MEDECIN", "INFIRMIER", "PATIENT"})
public class PortailRendezVous {
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    @PersistenceContext
    EntityManager em;
    @Resource
    SessionContext ctx;

    public List<String> specialites() {
        return em.createQuery("SELECT DISTINCT m.specialite FROM Medecin m "
                + "WHERE m.specialite IS NOT NULL ORDER BY m.specialite", String.class)
                .getResultList();
    }

    /** Un patient voit toujours sa propre fiche, le personnel choisit le numéro. */
    public Long patientCible(Long demande) {
        return ctx.isCallerInRole("PATIENT") ? Proprietaire.patientConnecte(em, ctx) : demande;
    }

    public List<Choix> rendezVous(Long patientId) {
        Long cible = patientCible(patientId);
        return em.createQuery("SELECT r FROM RendezVous r WHERE r.patient.id = :id "
                        + "AND r.statut = :s AND r.creneau.debut > :now ORDER BY r.creneau.debut",
                        RendezVous.class)
                .setParameter("id", cible)
                .setParameter("s", StatutRendezVous.PREVU)
                .setParameter("now", LocalDateTime.now())
                .getResultList().stream()
                .map(r -> new Choix(r.id, FORMAT.format(r.creneau.debut) + (r.confirme ? " ✓" : "")))
                .toList();
    }

    /** Rendez-vous passés qui attendent le constat de présence. */
    public List<Choix> aCloturer(Long patientId) {
        Long cible = patientCible(patientId);
        return em.createQuery("SELECT r FROM RendezVous r WHERE r.patient.id = :id "
                        + "AND r.statut = :s AND r.creneau.debut <= :now ORDER BY r.creneau.debut",
                        RendezVous.class)
                .setParameter("id", cible)
                .setParameter("s", StatutRendezVous.PREVU)
                .setParameter("now", LocalDateTime.now())
                .getResultList().stream()
                .map(r -> new Choix(r.id, FORMAT.format(r.creneau.debut)))
                .toList();
    }

    public List<Choix> propositions(Long patientId) {
        Long cible = patientCible(patientId);
        return em.createQuery("SELECT a FROM AttenteRendezVous a WHERE a.patient.id = :id "
                        + "AND a.expireLe > :now", AttenteRendezVous.class)
                .setParameter("id", cible)
                .setParameter("now", LocalDateTime.now())
                .getResultList().stream()
                .map(a -> new Choix(a.id, FORMAT.format(a.creneauPropose.debut)))
                .toList();
    }

    public Long medecinConnecte() {
        return em.createQuery("SELECT m.id FROM Medecin m WHERE m.login = :l", Long.class)
                .setParameter("l", ctx.getCallerPrincipal().getName())
                .getResultList().stream().findFirst()
                .orElseThrow(() -> new AgendaException("Aucune fiche médecin liée à ce compte"));
    }
}
