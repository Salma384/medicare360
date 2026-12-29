package ma.upf.medicare.agenda;

import jakarta.annotation.security.RolesAllowed;
import jakarta.annotation.Resource;
import jakarta.ejb.SessionContext;
import jakarta.ejb.Stateless;
import jakarta.enterprise.event.Event;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import java.time.LocalDateTime;
import ma.upf.medicare.audit.Audite;
import ma.upf.medicare.patient.Patient;
import ma.upf.medicare.personnel.Medecin;

@Stateless
@RolesAllowed({"ADMIN", "MEDECIN", "INFIRMIER", "PATIENT"})
public class ListeAttenteService {
    @PersistenceContext
    EntityManager em;
    @Inject
    Event<EvenementRdv> evenements;
    @Resource
    SessionContext ctx;

    @Audite(action = "INSCRIPTION", entite = "AttenteRendezVous")
    public Long inscrire(Long medecinId, Long patientId) {
        Medecin m = em.find(Medecin.class, medecinId);
        Long cible = ctx.isCallerInRole("PATIENT")
                ? Proprietaire.patientConnecte(em, ctx) : patientId;
        Patient p = em.find(Patient.class, cible);
        if (m == null || p == null) {
            throw new AgendaException("Médecin ou patient introuvable");
        }
        AttenteRendezVous a = new AttenteRendezVous();
        a.medecin = m;
        a.patient = p;
        em.persist(a);
        return a.id;
    }

    @Audite(action = "ACCEPTATION", entite = "AttenteRendezVous")
    public Long accepter(Long attenteId) {
        AttenteRendezVous a = em.find(AttenteRendezVous.class, attenteId,
                LockModeType.PESSIMISTIC_WRITE);
        if (a == null || a.creneauPropose == null || !a.expireLe.isAfter(LocalDateTime.now())) {
            throw new AgendaException("Aucune proposition valide");
        }
        Proprietaire.verifier(em, ctx, a.patient);
        ReglesReservation.verifier(em, a.creneauPropose, a.patient,
                ctx.isCallerInRole("PATIENT"));
        RendezVous r = new RendezVous();
        r.patient = a.patient;
        r.creneau = a.creneauPropose;
        r.confirme = true;
        em.persist(r);
        em.remove(a);
        return r.id;
    }

    @Audite(action = "CONFIRMATION", entite = "RendezVous")
    public void confirmerPresence(Long rdvId) {
        trouverPrevu(rdvId).confirme = true;
    }

    @Audite(action = "ANNULATION", entite = "RendezVous")
    public void annuler(Long rdvId) {
        RendezVous r = trouverPrevu(rdvId);
        LocalDateTime maintenant = LocalDateTime.now();
        if (!annulable(r.creneau.debut, maintenant)) {
            throw new AgendaException("Annulation impossible à moins de 2 h du rendez-vous");
        }
        r.statut = StatutRendezVous.ANNULE;
        RegleRM01.proposer(em, r.creneau, maintenant, evenements);
    }

    /** Après le rendez-vous : présent ou absent. Les absences alimentent le blocage RM-06. */
    @RolesAllowed({"ADMIN", "MEDECIN", "INFIRMIER"})
    @Audite(action = "CLOTURE", entite = "RendezVous")
    public void cloturer(Long rdvId, boolean present) {
        RendezVous r = trouverPrevu(rdvId);
        if (r.creneau.debut.isAfter(LocalDateTime.now())) {
            throw new AgendaException("Ce rendez-vous n'a pas encore eu lieu");
        }
        r.statut = present ? StatutRendezVous.HONORE : StatutRendezVous.ABSENT;
    }

    static boolean annulable(LocalDateTime debut, LocalDateTime maintenant) {
        return !maintenant.plusHours(2).isAfter(debut);
    }

    private RendezVous trouverPrevu(Long id) {
        RendezVous r = em.find(RendezVous.class, id, LockModeType.PESSIMISTIC_WRITE);
        if (r == null || r.statut != StatutRendezVous.PREVU) {
            throw new AgendaException("Rendez-vous introuvable ou déjà clos");
        }
        Proprietaire.verifier(em, ctx, r.patient);
        return r;
    }
}
