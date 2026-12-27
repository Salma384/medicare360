package ma.upf.medicare.pharmacy.repository;

import ma.upf.medicare.pharmacy.entity.Lot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.time.LocalDate;
import jakarta.persistence.LockModeType;

public interface LotRepository extends JpaRepository<Lot, Long> {

    List<Lot> findByMedicamentId(Long medicamentId);

    Optional<Lot> findByIdAndMedicamentId(Long id, Long medicamentId);

    Optional<Lot> findByMedicamentIdAndNumeroLot(Long medicamentId, String numeroLot);

    boolean existsByMedicamentIdAndNumeroLot(Long medicamentId, String numeroLot);

    boolean existsByMedicamentIdAndNumeroLotAndIdNot(Long medicamentId, String numeroLot, Long id);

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

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select l from Lot l where l.medicament.id = :medicamentId and l.quantite > 0 and l.dateExpiration > :dateReference order by l.dateExpiration asc, l.id asc")
    List<Lot> findLotsDisponiblesForUpdate(@Param("medicamentId") Long medicamentId, @Param("dateReference") LocalDate dateReference);

    @Query("select coalesce(sum(l.quantite), 0) from Lot l where l.medicament.id = :medicamentId and l.quantite > 0 and l.dateExpiration > :dateReference")
    Long calculerStockDisponible(@Param("medicamentId") Long medicamentId, @Param("dateReference") LocalDate dateReference);

    @Query("select l from Lot l where l.quantite > 0 and l.dateExpiration > :dateReference and l.dateExpiration <= :dateLimite order by l.dateExpiration, l.id")
    List<Lot> findLotsProchesPeremption(@Param("dateReference") LocalDate dateReference, @Param("dateLimite") LocalDate dateLimite);

    List<Lot> findByQuantiteGreaterThanAndDateExpirationLessThanEqual(Integer quantite, LocalDate dateReference);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select l from Lot l where l.id = :lotId and l.medicament.id = :medicamentId")
    Optional<Lot> findByIdAndMedicamentIdForUpdate(@Param("lotId") Long lotId, @Param("medicamentId") Long medicamentId);

    boolean existsByMedicamentId(Long medicamentId);
}
