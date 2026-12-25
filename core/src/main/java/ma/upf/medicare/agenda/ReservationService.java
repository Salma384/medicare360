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
@RolesAllowed({"ADMIN", "MEDECIN", "INFIRMIER"})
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
        Patient patient = em.find(Patient.class, patientId, LockModeType.PESSIMISTIC_WRITE);
        if (patient == null) {
            throw new AgendaException("Patient introuvable");
        }
        boolean conflit = em.createQuery(
                        "SELECT r FROM RendezVous r WHERE r.patient = :p", RendezVous.class)
                .setParameter("p", patient)
                .getResultStream()
                .anyMatch(r -> r.statut != StatutRendezVous.ANNULE
                        && chevauche(c.debut, c.duree, r.creneau.debut, r.creneau.duree));
        if (conflit) {
            throw new AgendaException("Le patient a déjà un rendez-vous à cette heure");
        }
	
	verifierRM06(c, patient);
        c.reserve = true;
        RendezVous rdv = new RendezVous();
        rdv.patient = patient;
        rdv.creneau = c;
        em.persist(rdv);
        return rdv.id;
    }

    private void verifierRM06(Creneau c, Patient patient) {
        em.lock(c.medecin, LockModeType.PESSIMISTIC_WRITE);
        var jour = c.debut.toLocalDate();
        long duJour = em.createQuery("SELECT COUNT(r) FROM RendezVous r "
                        + "WHERE r.creneau.medecin = :m AND r.statut <> :s "
                        + "AND r.creneau.debut >= :d AND r.creneau.debut < :f", Long.class)
                .setParameter("m", c.medecin)
                .setParameter("s", StatutRendezVous.ANNULE)
                .setParameter("d", jour.atStartOfDay())
                .setParameter("f", jour.plusDays(1).atStartOfDay())
                .getSingleResult();
        long futurs = em.createQuery("SELECT COUNT(r) FROM RendezVous r "
                        + "WHERE r.patient = :p AND r.statut = :s "
                        + "AND r.creneau.debut > :now", Long.class)
                .setParameter("p", patient)
                .setParameter("s", StatutRendezVous.PREVU)
                .setParameter("now", LocalDateTime.now())
                .getSingleResult();
        RegleRM06.verifierLimites(duJour, futurs);

        if (ctx.isCallerInRole("PATIENT")) {
            var absences = em.createQuery("SELECT r.creneau.debut FROM RendezVous r "
                            + "WHERE r.patient = :p AND r.statut = :s", LocalDateTime.class)
                    .setParameter("p", patient)
                    .setParameter("s", StatutRendezVous.ABSENT)
                    .getResultList();
            if (RegleRM06.bloqueEnLigne(absences, LocalDateTime.now())) {
                throw new AgendaException("Réservation en ligne bloquée pendant 30 jours");
            }
        }
    }
}