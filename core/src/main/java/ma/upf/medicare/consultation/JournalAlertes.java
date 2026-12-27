package ma.upf.medicare.consultation;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.enterprise.event.TransactionPhase;
import java.util.logging.Logger;

/** Provisoire : à remplacer par un envoi JMS vers la pharmacie. */
@ApplicationScoped
public class JournalAlertes {
    private static final Logger LOG = Logger.getLogger(JournalAlertes.class.getName());

    void recevoir(@Observes(during = TransactionPhase.AFTER_SUCCESS) AlertePharmacien alerte) {
        LOG.warning(() -> "Alerte pharmacien, ordonnance " + alerte.ordonnanceId()
                + " forcée : " + alerte.conflits());
    }
}
