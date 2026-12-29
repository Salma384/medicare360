package ma.upf.medicare.pharmacy.repository;

import ma.upf.medicare.pharmacy.entity.Delivrance;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.Instant;
import java.util.Optional;

public interface DelivranceRepository extends JpaRepository<Delivrance, Long> {
 Optional<Delivrance> findByReferenceOrdonnance(String referenceOrdonnance);
 Optional<Delivrance> findByCleIdempotence(String cleIdempotence);
 boolean existsByReferenceOrdonnance(String referenceOrdonnance);
 Page<Delivrance> findAllByOrderByDateDelivranceDescIdDesc(Pageable pageable);
 Page<Delivrance> findByReferencePatientOrderByDateDelivranceDesc(String referencePatient, Pageable pageable);
 Page<Delivrance> findByDateDelivranceBetween(Instant debut, Instant fin, Pageable pageable);
 @Query("select distinct d from Delivrance d left join fetch d.lignes where d.id = :id")
 Optional<Delivrance> findWithLignesById(@Param("id") Long id);
 @Query("select count(l) > 0 from LigneDelivrance l where l.medicament.id = :medicamentId")
 boolean existsLigneForMedicament(@Param("medicamentId") Long medicamentId);
 @Query("select count(a) > 0 from AllocationLot a where a.lot.id = :lotId")
 boolean existsAllocationForLot(@Param("lotId") Long lotId);
}
