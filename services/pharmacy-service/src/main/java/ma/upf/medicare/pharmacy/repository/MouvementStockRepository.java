package ma.upf.medicare.pharmacy.repository;

import ma.upf.medicare.pharmacy.entity.MouvementStock;
import ma.upf.medicare.pharmacy.enums.TypeMouvement;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.Instant;
import java.util.List;

public interface MouvementStockRepository extends JpaRepository<MouvementStock, Long> {
 Page<MouvementStock> findByMedicamentId(Long medicamentId, Pageable pageable);
 Page<MouvementStock> findByLotId(Long lotId, Pageable pageable);
 Page<MouvementStock> findByReferenceDelivrance(String referenceDelivrance, Pageable pageable);
 Page<MouvementStock> findByType(TypeMouvement type, Pageable pageable);
 Page<MouvementStock> findByDateMouvementBetween(Instant debut, Instant fin, Pageable pageable);
 List<MouvementStock> findByReferenceOperation(String referenceOperation);
 boolean existsByMedicamentId(Long medicamentId);
 boolean existsByLotId(Long lotId);
 @Query("select m from MouvementStock m where (:medicamentId is null or m.medicament.id = :medicamentId) and (:lotId is null or m.lot.id = :lotId) and (:type is null or m.type = :type) and (:debut is null or m.dateMouvement >= :debut) and (:fin is null or m.dateMouvement <= :fin) and (:referenceOperation is null or m.referenceOperation = :referenceOperation) order by m.dateMouvement desc, m.id desc")
 Page<MouvementStock> rechercher(@Param("medicamentId") Long medicamentId, @Param("lotId") Long lotId, @Param("type") TypeMouvement type, @Param("debut") Instant debut, @Param("fin") Instant fin, @Param("referenceOperation") String referenceOperation, Pageable pageable);
}
