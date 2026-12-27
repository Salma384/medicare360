package ma.upf.medicare.agenda;

import jakarta.ejb.Schedule;
import jakarta.ejb.Singleton;
import jakarta.ejb.Startup;
import jakarta.enterprise.event.Event;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.time.LocalDateTime;

@Singleton
@Startup
public class TachesRendezVous {
    @PersistenceContext
    EntityManager em;
    @Inject
    Event<EvenementRdv> evenements;

    @Schedule(hour = "*", minute = "*", persistent = false)
    public void executer() {
        LocalDateTime maintenant = LocalDateTime.now();
        expirerPropositions(maintenant);
        libererNonConfirmes(maintenant);
        envoyerRappels(maintenant);
    }

    void expirerPropositions(LocalDateTime maintenant) {
        var expirees = em.createQuery("SELECT a FROM AttenteRendezVous a "
                        + "WHERE a.expireLe <= :now", AttenteRendezVous.class)
                .setParameter("now", maintenant)
                .getResultList();
        for (AttenteRendezVous a : expirees) {
            Creneau c = a.creneauPropose;
            em.remove(a);
            em.flush();
            RegleRM01.proposer(em, c, maintenant, evenements);
        }
    }

    void libererNonConfirmes(LocalDateTime maintenant) {
        var candidats = em.createQuery("SELECT r FROM RendezVous r WHERE r.statut = :s "
                        + "AND r.confirme = false AND r.creneau.debut > :now "
                        + "AND r.creneau.debut <= :limite", RendezVous.class)
                .setParameter("s", StatutRendezVous.PREVU)
                .setParameter("now", maintenant)
                .setParameter("limite", maintenant.plusHours(24))
                .getResultList();
        for (RendezVous r : candidats) {
            if (RegleRM01.aLiberer(r, maintenant)) {
                r.statut = StatutRendezVous.ANNULE;
                evenements.fire(new EvenementRdv("LIBERATION", r.patient.getId(), r.creneau.debut));
                RegleRM01.proposer(em, r.creneau, maintenant, evenements);
                em.flush();
            }
        }
    }

    /** Rappel à J-1. Il part avant la limite des 24 h, pour laisser le temps de confirmer. */
    void envoyerRappels(LocalDateTime maintenant) {
        var aRappeler = em.createQuery("SELECT r FROM RendezVous r WHERE r.statut = :s "
                        + "AND r.rappelEnvoye = false AND r.creneau.debut > :now "
                        + "AND r.creneau.debut <= :limite", RendezVous.class)
                .setParameter("s", StatutRendezVous.PREVU)
                .setParameter("now", maintenant)
                .setParameter("limite", maintenant.plusHours(48))
                .getResultList();
        for (RendezVous r : aRappeler) {
            r.rappelEnvoye = true;
            evenements.fire(new EvenementRdv("RAPPEL", r.patient.getId(), r.creneau.debut));
        }
    }
}
