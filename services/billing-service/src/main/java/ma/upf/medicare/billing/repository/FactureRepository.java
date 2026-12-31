package ma.upf.medicare.billing.repository;

import jakarta.persistence.LockModeType;
import ma.upf.medicare.billing.entity.Facture;
import ma.upf.medicare.billing.enums.StatutFacture;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface FactureRepository extends JpaRepository<Facture, Long> {
    Optional<Facture> findByReferenceOperation(String referenceOperation);
    Page<Facture> findByReferencePatient(String referencePatient, Pageable pageable);
    List<Facture> findByStatut(StatutFacture statut);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT f FROM Facture f WHERE f.id = :id")
    Optional<Facture> findByIdForUpdate(@Param("id") Long id);
}
