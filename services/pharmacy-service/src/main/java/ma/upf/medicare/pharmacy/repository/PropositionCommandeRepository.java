package ma.upf.medicare.pharmacy.repository;

import ma.upf.medicare.pharmacy.entity.PropositionCommandeFournisseur;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface PropositionCommandeRepository extends JpaRepository<PropositionCommandeFournisseur, Long> {
 Page<PropositionCommandeFournisseur> findByMedicamentId(Long medicamentId, Pageable pageable);
 Optional<PropositionCommandeFournisseur> findByAlerteId(Long alerteId);
 Page<PropositionCommandeFournisseur> findByStatut(String statut, Pageable pageable);
 boolean existsByAlerteId(Long alerteId);
 boolean existsByMedicamentId(Long medicamentId);
}
