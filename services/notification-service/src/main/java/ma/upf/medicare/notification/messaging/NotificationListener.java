package ma.upf.medicare.notification.messaging;

import jakarta.jms.TextMessage;
import ma.upf.medicare.notification.service.NotificationService;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

@Component
public class NotificationListener {

    private final NotificationService notificationService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public NotificationListener(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @JmsListener(destination = "${notification.jms.alerts-queue:stock.alerts}", containerFactory = "queueListenerFactory")
    public void onStockAlert(Object payload) {
        if (payload instanceof NotificationEvent event) {
            if (event.eventId() == null) {
                return;
            }
            notificationService.enregistrer(
                event.eventId(),
                event.destinataireId() != null ? event.destinataireId() : "PHARMACIEN",
                event.eventType(),
                "Alerte Pharmacie : " + event.eventType(),
                event.message() != null ? event.message() : "Événement reçu",
                "IN_APP"
            );
            return;
        }
        String json = extractJson(payload);
        if (json != null) {
            NotificationEvent parsed = parseJsonEvent(json, "PHARMACIEN");
            notificationService.enregistrer(
                parsed.eventId(),
                parsed.destinataireId(),
                parsed.eventType(),
                "Alerte Pharmacie : " + parsed.eventType(),
                parsed.message(),
                "IN_APP"
            );
        }
    }

    @JmsListener(
            destination = "${notification.jms.events-topic:medicare.events}",
            containerFactory = "topicListenerFactory",
            subscription = "notification-medicare-events"
    )
    public void onMedicareTopicMessage(Object payload) {
        String json = extractJson(payload);
        if (json != null) {
            NotificationEvent parsed = parseJsonEvent(json, "PHARMACIEN");
            notificationService.enregistrer(
                parsed.eventId(),
                parsed.destinataireId(),
                parsed.eventType(),
                "Alerte Pharmacie : " + parsed.eventType(),
                parsed.message(),
                "IN_APP"
            );
        }
    }

    private String extractJson(Object payload) {
        if (payload instanceof String s) {
            return s;
        }
        if (payload instanceof TextMessage tm) {
            try {
                return tm.getText();
            } catch (jakarta.jms.JMSException exception) {
                throw new IllegalStateException("Lecture du message JMS impossible", exception);
            }
        }
        return null;
    }

    private NotificationEvent parseJsonEvent(String json, String defaultDestinataire) {
        try {
            JsonNode node = objectMapper.readTree(json);
            if (node.isTextual()) {
                node = objectMapper.readTree(node.asText());
            }
            if (!node.isObject()) {
                throw new IllegalArgumentException("Objet JSON attendu pour un evenement JMS");
            }
            String eventType = node.path("eventType").asText("EVENEMENT_METIER");
            String eventId = node.hasNonNull("eventId")
                ? node.get("eventId").asText()
                : UUID.nameUUIDFromBytes(json.getBytes(StandardCharsets.UTF_8)).toString();
            String destinataire = node.hasNonNull("destinataireId")
                ? node.get("destinataireId").asText()
                : (node.hasNonNull("referenceMedecin") ? node.get("referenceMedecin").asText() : defaultDestinataire);
            String message = node.hasNonNull("message")
                ? node.get("message").asText()
                : json;
            return new NotificationEvent(eventId, eventType, destinataire, message);
        } catch (Exception exception) {
            throw new IllegalStateException("Traitement de l'evenement JMS echoue", exception);
        }
    }

    @JmsListener(destination = "${notification.jms.lab-critiques-queue:lab.resultats.critiques}", containerFactory = "queueListenerFactory")
    public void onMedicareMessage(Object payload) {
        if (payload instanceof NotificationEvent event) {
            onMedicareEvent(event);
            return;
        }
        String json = null;
        if (payload instanceof String s) {
            json = s;
        } else if (payload instanceof TextMessage tm) {
            try {
                json = tm.getText();
            } catch (jakarta.jms.JMSException exception) {
                throw new IllegalStateException("Lecture du message JMS impossible", exception);
            }
        }
        if (json != null) {
            try {
                JsonNode node = objectMapper.readTree(json);
                if (node.isTextual()) {
                    node = objectMapper.readTree(node.asText());
                }
                if (!node.isObject()) {
                    throw new IllegalArgumentException("Objet JSON attendu pour un evenement JMS");
                }
                String eventType = node.path("eventType").asText("EVENEMENT_METIER");
                String eventId = node.hasNonNull("eventId")
                    ? node.get("eventId").asText()
                    : UUID.nameUUIDFromBytes(json.getBytes(StandardCharsets.UTF_8)).toString();
                String destinataire = node.hasNonNull("destinataireId")
                    ? node.get("destinataireId").asText()
                    : (node.hasNonNull("referenceMedecin") ? node.get("referenceMedecin").asText() : "MEDECIN");
                String message = node.hasNonNull("message")
                    ? node.get("message").asText()
                    : json;
                onMedicareEvent(new NotificationEvent(eventId, eventType, destinataire, message));
            } catch (Exception exception) {
                throw new IllegalStateException("Traitement de l'evenement JMS echoue", exception);
            }
        }
    }

    public void onMedicareEvent(NotificationEvent event) {
        if (event == null || event.eventId() == null) {
            return;
        }
        String destinataire = event.destinataireId() != null ? event.destinataireId() : "MEDECIN";
        notificationService.enregistrer(
            event.eventId(),
            destinataire,
            event.eventType(),
            "Notification MediCare360 : " + event.eventType(),
            event.message() != null ? event.message() : "Événement métier reçu",
            "IN_APP"
        );
    }

    public record NotificationEvent(String eventId, String eventType, String destinataireId, String message) {}
}
