package ma.upf.medicare.billing.repository;

import ma.upf.medicare.billing.entity.Facture;
import ma.upf.medicare.billing.enums.StatutFacture;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface FactureRepository extends JpaRepository<Facture, Long> {
    Optional<Facture> findByReferenceOperation(String referenceOperation);
    Page<Facture> findByReferencePatient(String referencePatient, Pageable pageable);
    List<Facture> findByStatut(StatutFacture statut);
}
