package ma.upf.medicare.pharmacy.repository;

import ma.upf.medicare.pharmacy.entity.Lot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface LotRepository extends JpaRepository<Lot, Long> {

    List<Lot> findByMedicamentId(Long medicamentId);

    Optional<Lot> findByMedicamentIdAndNumeroLot(Long medicamentId, String numeroLot);

    boolean existsByMedicamentIdAndNumeroLot(Long medicamentId, String numeroLot);

    boolean existsByMedicamentIdAndNumeroLotAndIdNot(Long medicamentId, String numeroLot, Long id);

    boolean existsByMedicamentId(Long medicamentId);

    /**
     * Calcule la quantité totale physique d'un médicament (lots expirés inclus).
     */
    @Query("""
        SELECT COALESCE(SUM(l.quantite), 0)
        FROM Lot l
        WHERE l.medicament.id = :medicamentId
        """)
    Long calculerStockTotal(@Param("medicamentId") Long medicamentId);

    /**
     * Calcule la quantité totale physique pour une liste de médicaments en une seule requête (évite le N+1).
     */
    @Query("""
        SELECT l.medicament.id, COALESCE(SUM(l.quantite), 0)
        FROM Lot l
        WHERE l.medicament.id IN :medicamentIds
        GROUP BY l.medicament.id
        """)
    List<Object[]> calculerStocksParMedicaments(@Param("medicamentIds") List<Long> medicamentIds);
}
