package ma.upf.medicare.pharmacy.repository;

import ma.upf.medicare.pharmacy.entity.AlerteStock;
import ma.upf.medicare.pharmacy.enums.StatutAlerte;
import ma.upf.medicare.pharmacy.enums.TypeAlerte;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;

public interface AlerteStockRepository extends JpaRepository<AlerteStock, Long> {
 Page<AlerteStock> findByMedicamentId(Long medicamentId, Pageable pageable);
 Page<AlerteStock> findByLotId(Long lotId, Pageable pageable);
 Page<AlerteStock> findByType(TypeAlerte type, Pageable pageable);
 Page<AlerteStock> findByStatut(StatutAlerte statut, Pageable pageable);
 List<AlerteStock> findByStatutIn(List<StatutAlerte> statuts);
 boolean existsByMedicamentIdAndTypeAndStatutIn(Long medicamentId, TypeAlerte type, List<StatutAlerte> statuts);
 boolean existsByLotIdAndTypeAndStatutIn(Long lotId, TypeAlerte type, List<StatutAlerte> statuts);
 boolean existsByLotId(Long lotId);
 boolean existsByMedicamentId(Long medicamentId);
 @Lock(LockModeType.PESSIMISTIC_WRITE)
 @Query("select a from AlerteStock a where a.medicament.id = :medicamentId and a.type = :type and a.statut in :statuts")
 Optional<AlerteStock> findActiveForMedicamentForUpdate(@Param("medicamentId") Long medicamentId, @Param("type") TypeAlerte type, @Param("statuts") List<StatutAlerte> statuts);
 @Lock(LockModeType.PESSIMISTIC_WRITE)
 @Query("select a from AlerteStock a where a.lot.id = :lotId and a.type = :type and a.statut in :statuts")
 Optional<AlerteStock> findActiveForLotForUpdate(@Param("lotId") Long lotId, @Param("type") TypeAlerte type, @Param("statuts") List<StatutAlerte> statuts);
}
