package ma.upf.medicare.pharmacy.repository;

import ma.upf.medicare.pharmacy.entity.OutboxEvent;
import ma.upf.medicare.pharmacy.enums.StatutOutbox;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, Long> {
 Optional<OutboxEvent> findByEventId(String eventId);
 List<OutboxEvent> findByStatutOrderByDateCreationAscIdAsc(StatutOutbox statut, Pageable pageable);
 List<OutboxEvent> findByStatut(StatutOutbox statut);
 @Lock(LockModeType.PESSIMISTIC_WRITE)
 @Query("select e from OutboxEvent e where e.statut in :statuts order by e.dateCreation asc, e.id asc")
 List<OutboxEvent> reserverAtraiter(@Param("statuts") List<StatutOutbox> statuts, Pageable pageable);
}
