package ma.upf.medicare.notification.repository;

import ma.upf.medicare.notification.document.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.Optional;

public interface NotificationRepository extends MongoRepository<Notification, String> {
    Optional<Notification> findByEventId(String eventId);
    Page<Notification> findByDestinataireIdOrderByDateCreationDesc(String destinataireId, Pageable pageable);
    long countByDestinataireIdAndLueFalse(String destinataireId);
}
