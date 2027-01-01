package ma.upf.medicare.notification.service;

import ma.upf.medicare.notification.document.Notification;
import ma.upf.medicare.notification.repository.NotificationRepository;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

@Service
public class CriticalResultEmailService {
    private final ObjectProvider<RecipientEmailResolver> recipients;
    private final EmailNotificationService emails;
    private final NotificationRepository repository;

    public CriticalResultEmailService(ObjectProvider<RecipientEmailResolver> recipients,
            EmailNotificationService emails, NotificationRepository repository) {
        this.recipients = recipients;
        this.emails = emails;
        this.repository = repository;
    }

    public void send(Notification notification) {
        if (!"ResultatCritiqueDetecte".equals(notification.getType()) || notification.getEmailSentAt() != null) {
            return;
        }
        RecipientEmailResolver resolver = recipients.getIfAvailable();
        if (resolver == null) {
            throw new IllegalStateException("RecipientEmailResolver requis pour le medecin prescripteur");
        }
        emails.envoyerEmail(resolver.resolve(notification.getDestinataireId()),
            "Alerte Critique RM-05", notification.getMessage());
        notification.marquerEmailEnvoye();
        repository.save(notification);
    }
}
