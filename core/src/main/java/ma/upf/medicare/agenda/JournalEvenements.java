package ma.upf.medicare.agenda;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.enterprise.event.TransactionPhase;
import java.util.logging.Logger;

/** Provisoire : à remplacer par l'envoi JMS quand le service de notifications existera. */
@ApplicationScoped
public class JournalEvenements {
    private static final Logger LOG = Logger.getLogger(JournalEvenements.class.getName());

    void recevoir(@Observes(during = TransactionPhase.AFTER_SUCCESS) EvenementRdv e) {
        LOG.info(() -> "Evenement " + e.type() + " patient=" + e.patientId() + " rdv=" + e.debut());
    }
}
