package ma.upf.medicare.agenda;

import jakarta.ejb.Asynchronous;
import jakarta.ejb.Stateless;
import jakarta.enterprise.event.Event;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.time.LocalDateTime;

/**
 * Rappels à J-1, exécutés en parallèle du Timer dans leur propre transaction :
 * un échec des rappels n'annule pas les libérations de créneaux (RM-01).
 */
@Stateless
public class RappelService {
    @PersistenceContext
    EntityManager em;
    @Inject
    Event<EvenementRdv> evenements;

    /**
     * Le rappel part avant la limite des 24 h, pour laisser le temps de confirmer.
     * Les rendez-vous non confirmés à moins de 24 h sont exclus : RM-01 les modifie au même moment.
     */
    @Asynchronous
    public void envoyerRappels(LocalDateTime maintenant) {
        var aRappeler = em.createQuery("SELECT r FROM RendezVous r WHERE r.statut = :s "
                        + "AND r.rappelEnvoye = false AND r.creneau.debut > :now "
                        + "AND r.creneau.debut <= :limite "
                        + "AND (r.confirme = true OR r.creneau.debut > :seuil)", RendezVous.class)
                .setParameter("s", StatutRendezVous.PREVU)
                .setParameter("now", maintenant)
                .setParameter("limite", maintenant.plusHours(48))
                .setParameter("seuil", maintenant.plusHours(24))
                .getResultList();
        for (RendezVous r : aRappeler) {
            r.rappelEnvoye = true;
            evenements.fire(new EvenementRdv("RAPPEL", r.patient.getId(), r.creneau.debut));
        }
    }
}
