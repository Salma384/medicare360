package ma.upf.medicare.notification.messaging;

import ma.upf.medicare.notification.service.NotificationService;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.stereotype.Component;

@Component
public class NotificationListener {

    private final NotificationService notificationService;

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
