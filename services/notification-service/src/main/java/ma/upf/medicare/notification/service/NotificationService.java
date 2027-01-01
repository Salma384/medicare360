package ma.upf.medicare.notification.service;

import ma.upf.medicare.notification.document.Notification;
import ma.upf.medicare.notification.repository.NotificationRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

@Service
public class NotificationService {

    private final NotificationRepository repository;
    private CriticalResultEmailService criticalEmails;

    @org.springframework.beans.factory.annotation.Autowired
    public void setCriticalEmails(CriticalResultEmailService criticalEmails) {
        this.criticalEmails = criticalEmails;
    }

    public NotificationService(NotificationRepository repository) {
        this.repository = repository;
    }

    public Notification enregistrer(String eventId, String destinataireId, String type, String titre, String message, String canal) {
        Notification notification = repository.findByEventId(eventId)
            .orElseGet(() -> repository.save(new Notification(eventId, destinataireId, type, titre, message, canal)));
        if (criticalEmails != null) {
            criticalEmails.send(notification);
        }
        return notification;
    }

    public Page<Notification> listerPourUtilisateur(String destinataireId, Pageable pageable) {
        return repository.findByDestinataireIdOrderByDateCreationDesc(destinataireId, pageable);
    }

    public long compterNonLues(String destinataireId) {
        return repository.countByDestinataireIdAndLueFalse(destinataireId);
    }

    public Notification marquerLue(String id, String destinataireId) {
        Notification n = repository.findById(id).orElseThrow(() -> new IllegalArgumentException("Notification introuvable"));
        if (!n.getDestinataireId().equals(destinataireId)) {
            throw new SecurityException("Accès refusé à cette notification");
        }
        n.marquerLue();
        return repository.save(n);
    }
}
