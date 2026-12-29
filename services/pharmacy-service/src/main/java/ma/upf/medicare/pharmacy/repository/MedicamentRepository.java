package ma.upf.medicare.pharmacy.repository;

import ma.upf.medicare.pharmacy.entity.Medicament;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

import java.util.Optional;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MedicamentRepository extends JpaRepository<Medicament, Long> {

    Optional<Medicament> findByCode(String code);

    boolean existsByCode(String code);

    boolean existsByCodeAndIdNot(String code, Long id);

    Page<Medicament> findByNomContainingIgnoreCase(String nom, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from Medicament m where m.id = :id")
    Optional<Medicament> findByIdForUpdate(@Param("id") Long id);

    @Query("select m.id from Medicament m where (:afterId is null or m.id > :afterId) order by m.id asc")
    List<Long> findIdsAfter(@Param("afterId") Long afterId, Pageable pageable);
}
