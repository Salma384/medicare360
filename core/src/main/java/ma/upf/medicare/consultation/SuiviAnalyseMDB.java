package ma.upf.medicare.consultation;

import jakarta.ejb.ActivationConfigProperty;
import jakarta.ejb.EJB;
import jakarta.ejb.EJBException;
import jakarta.ejb.MessageDriven;
import jakarta.jms.JMSException;
import jakarta.jms.Message;
import jakarta.jms.MessageListener;
import jakarta.json.Json;
import jakarta.json.JsonObject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import java.io.StringReader;
import java.util.List;
import ma.upf.medicare.audit.AuditService;
import ma.upf.medicare.audit.JournalAudit;

/**
 * Reçoit du laboratoire l'avancement d'une demande d'analyses (F-20).
 * Un message invalide lève une exception : la transaction est annulée, le broker le
 * redistribue puis le place dans la file d'erreur (DLQ).
 */
@MessageDriven(activationConfig = {
    @ActivationConfigProperty(propertyName = "destinationLookup",
            propertyValue = "java:/jms/queue/lab.resultats"),
    @ActivationConfigProperty(propertyName = "destinationType",
            propertyValue = "jakarta.jms.Queue")
})
public class SuiviAnalyseMDB implements MessageListener {
    private static final List<String> CYCLE =
            List.of("DEMANDEE", "PRELEVEE", "EN_ANALYSE", "VALIDEE", "TRANSMISE");

    @PersistenceContext
    EntityManager em;
    @EJB
    AuditService audit;

    @Override
    public void onMessage(Message message) {
        JsonObject contenu;
        try (var lecteur = Json.createReader(new StringReader(message.getBody(String.class)))) {
            contenu = lecteur.readObject();
        } catch (JMSException e) {
            throw new EJBException(e);
        }
        long id = contenu.getJsonNumber("demandeId").longValueExact();
        String statut = contenu.getString("statut");
        // Verrou : deux messages de la même demande sont traités l'un après l'autre
        DemandeAnalyse demande = em.find(DemandeAnalyse.class, id, LockModeType.PESSIMISTIC_WRITE);
        if (demande == null || !CYCLE.contains(statut)) {
            throw new IllegalArgumentException("Message d'analyse invalide : " + contenu);
        }
        // Un message répété ou arrivé en retard ne fait jamais reculer le statut
        if (CYCLE.indexOf(statut) > CYCLE.indexOf(demande.statut)) {
            demande.statut = statut;
            audit.enregistrer(new JournalAudit("lab-service", "STATUT " + statut,
                    "DemandeAnalyse", String.valueOf(id), null));
        }
    }
}
