package ma.upf.medicare.agenda;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import ma.upf.medicare.patient.Patient;

/** Contrôles communs à la réservation et à l'acceptation d'une proposition. */
class ReglesReservation {
    static void verifier(EntityManager em, Creneau c, Patient patient, boolean enLigne) {
        boolean conflit = em.createQuery(
                        "SELECT r FROM RendezVous r WHERE r.patient = :p", RendezVous.class)
                .setParameter("p", patient)
                .getResultStream()
                .anyMatch(r -> r.statut != StatutRendezVous.ANNULE
                        && ReservationService.chevauche(
                                c.debut, c.duree, r.creneau.debut, r.creneau.duree));
        if (conflit) {
            throw new AgendaException("Le patient a déjà un rendez-vous à cette heure");
        }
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
        if (enLigne) {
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
