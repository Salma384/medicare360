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

    @JmsListener(destination = "${notification.jms.alerts-queue:stock.alerts}")
    public void onStockAlert(NotificationEvent event) {
        if (event == null || event.eventId() == null) {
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
    }

    @JmsListener(destination = "${notification.jms.events-topic:medicare.events}")
    @JmsListener(destination = "${notification.jms.lab-critiques-queue:lab.resultats.critiques}")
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
            } catch (Exception ignored) {
            }
        }
        if (json != null) {
            try {
                JsonNode node = objectMapper.readTree(json);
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
            } catch (Exception ignored) {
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
