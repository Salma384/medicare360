package ma.upf.medicare.lab.repository;

import ma.upf.medicare.lab.entity.OutboxEvent;
import ma.upf.medicare.lab.enums.StatutOutbox;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, Long> {
    List<OutboxEvent> findByStatutOrderByDateCreationAscIdAsc(StatutOutbox statut, Pageable pageable);
}
