package ma.upf.medicare.lab.repository;

import ma.upf.medicare.lab.entity.DemandeAnalyse;
import ma.upf.medicare.lab.enums.StatutAnalyse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface DemandeAnalyseRepository extends JpaRepository<DemandeAnalyse, Long> {
    Optional<DemandeAnalyse> findByReferenceDemande(String referenceDemande);
    boolean existsByReferenceDemande(String referenceDemande);
    Page<DemandeAnalyse> findByReferencePatient(String referencePatient, Pageable pageable);
    Page<DemandeAnalyse> findByStatut(StatutAnalyse statut, Pageable pageable);
}
