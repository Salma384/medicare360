package ma.upf.medicare.messaging;

import jakarta.annotation.Resource;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import jakarta.jms.Destination;
import jakarta.jms.JMSConnectionFactory;
import jakarta.jms.JMSContext;
import jakarta.jms.JMSException;
import jakarta.jms.JMSRuntimeException;
import jakarta.jms.Queue;
import jakarta.jms.TextMessage;
import jakarta.jms.Topic;
import jakarta.json.Json;
import jakarta.json.JsonObject;
import ma.upf.medicare.agenda.EvenementRdv;
import ma.upf.medicare.consultation.AlertePharmacien;
import ma.upf.medicare.consultation.EvenementAnalyse;

/**
 * Publie les événements métier sur Artemis. L'envoi fait partie de la transaction JTA
 * de l'EJB appelant : un message ne part que si la base est validée.
 */
@ApplicationScoped
public class PublicationJms {
    @Inject
    @JMSConnectionFactory("java:/jms/MedicareCF")
    JMSContext jms;
    @Resource(lookup = "java:/jms/queue/lab.demandes")
    Queue demandesAnalyses;
    @Resource(lookup = "java:/jms/topic/evenements")
    Topic evenements;

    void analyse(@Observes EvenementAnalyse e) {
        var examens = Json.createArrayBuilder();
        e.examens().forEach(examens::add);
        envoyer(demandesAnalyses, "DEMANDE_ANALYSE", Json.createObjectBuilder()
                .add("demandeId", e.demandeId())
                .add("patientId", e.patientId())
                .add("examens", examens)
                .build());
    }

    void alerte(@Observes AlertePharmacien a) {
        var conflits = Json.createArrayBuilder();
        a.conflits().forEach(conflits::add);
        envoyer(evenements, "ALERTE_PHARMACIEN", Json.createObjectBuilder()
                .add("ordonnanceId", a.ordonnanceId())
                .add("conflits", conflits)
                .add("justification", a.justification())
                .build());
    }

    void rendezVous(@Observes EvenementRdv e) {
        envoyer(evenements, "RDV_" + e.type(), Json.createObjectBuilder()
                .add("patientId", e.patientId())
                .add("debut", e.debut().toString())
                .build());
    }

    /** La propriété "type" permet aux consommateurs de filtrer avec un sélecteur JMS. */
    private void envoyer(Destination destination, String type, JsonObject contenu) {
        try {
            TextMessage message = jms.createTextMessage(contenu.toString());
            message.setStringProperty("type", type);
            jms.createProducer().send(destination, message);
        } catch (JMSException e) {
            throw new JMSRuntimeException(e.getMessage(), e.getErrorCode(), e);
        }
    }
}
