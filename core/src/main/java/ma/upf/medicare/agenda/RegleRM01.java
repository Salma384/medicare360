package ma.upf.medicare.agenda;

import jakarta.enterprise.event.Event;
import jakarta.persistence.EntityManager;
import java.time.LocalDateTime;

class RegleRM01 {
    static boolean aLiberer(RendezVous r, LocalDateTime maintenant) {
        return r.statut == StatutRendezVous.PREVU && !r.confirme
                && !r.creneau.debut.isAfter(maintenant.plusHours(24));
    }

    /** Propose le créneau au premier patient en attente, pour 2 heures ; sinon le libère. */
    static void proposer(EntityManager em, Creneau c, LocalDateTime maintenant,
            Event<EvenementRdv> evenements) {
        var attente = c.debut.isAfter(maintenant)
                ? em.createQuery("SELECT a FROM AttenteRendezVous a WHERE a.medecin = :m "
                                + "AND a.creneauPropose IS NULL ORDER BY a.inscritLe, a.id",
                                AttenteRendezVous.class)
                        .setParameter("m", c.medecin)
                        .setMaxResults(1)
                        .getResultList()
                : java.util.List.<AttenteRendezVous>of();
        if (attente.isEmpty()) {
            c.reserve = false;
            return;
        }
        AttenteRendezVous premier = attente.get(0);
        premier.creneauPropose = c;
        premier.expireLe = maintenant.plusHours(2);
        c.reserve = true;
        evenements.fire(new EvenementRdv("PROPOSITION", premier.patient.getId(), c.debut));
    }
}
