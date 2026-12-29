package ma.upf.medicare.agenda;

import jakarta.annotation.security.RolesAllowed;
import jakarta.ejb.Remove;
import jakarta.ejb.Stateful;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import java.time.LocalDateTime;
import java.util.List;
import ma.upf.medicare.audit.Audite;
import ma.upf.medicare.patient.Patient;
import jakarta.annotation.Resource;
import jakarta.ejb.SessionContext;

@Stateful
@RolesAllowed({"ADMIN", "MEDECIN", "INFIRMIER", "PATIENT"})
public class ReservationService {
    @PersistenceContext
    EntityManager em;

    @Resource
    SessionContext ctx;

    String specialite;
    Long medecinId;
    Long creneauId;

    public List<MedecinDTO> choisirSpecialite(String choix) {
        specialite = choix;
        medecinId = null;
        creneauId = null;
        return em.createQuery("SELECT new ma.upf.medicare.agenda.MedecinDTO(m.id, m.nom, m.prenom) "
                        + "FROM Medecin m WHERE m.specialite = :s", MedecinDTO.class)
                .setParameter("s", choix)
                .getResultList();
    }

    public void choisirMedecin(Long id) {
        if (specialite == null) {
            throw new AgendaException("Choisissez d'abord une spécialité");
        }
        medecinId = id;
        creneauId = null;
    }

    public void choisirCreneau(Long id) {
        Creneau c = em.find(Creneau.class, id);
        if (c == null || !c.medecin.getId().equals(medecinId)) {
            throw new AgendaException("Créneau invalide pour ce médecin");
        }
        creneauId = id;
    }

    static boolean chevauche(LocalDateTime a, int dureeA, LocalDateTime b, int dureeB) {
        return a.isBefore(b.plusMinutes(dureeB)) && b.isBefore(a.plusMinutes(dureeA));
    }

    @Remove(retainIfException = true)
    @Audite(action = "RESERVATION", entite = "RendezVous")
    public Long confirmer(Long patientId) {
        if (creneauId == null) {
            throw new AgendaException("Choisissez d'abord un créneau");
        }
        Creneau c = em.find(Creneau.class, creneauId, LockModeType.PESSIMISTIC_WRITE);
        if (c == null || c.reserve) {
            throw new AgendaException("Ce créneau vient d'être réservé");
        }
        if (c.debut.isBefore(LocalDateTime.now())) {
            throw new AgendaException("Ce créneau est passé");
        }
        // Un patient ne réserve que pour lui-même, quel que soit l'identifiant envoyé
        Long cible = ctx.isCallerInRole("PATIENT") ? Proprietaire.patientConnecte(em, ctx) : patientId;
        Patient patient = em.find(Patient.class, cible, LockModeType.PESSIMISTIC_WRITE);
        if (patient == null) {
            throw new AgendaException("Patient introuvable");
        }
        ReglesReservation.verifier(em, c, patient, ctx.isCallerInRole("PATIENT"));
        c.reserve = true;
        RendezVous rdv = new RendezVous();
        rdv.patient = patient;
        rdv.creneau = c;
        // Réservé à moins de 24 h : confirmé d'office, sinon RM-01 le libérerait aussitôt
        rdv.confirme = c.debut.isBefore(LocalDateTime.now().plusHours(24));
        em.persist(rdv);
        return rdv.id;
    }
}
