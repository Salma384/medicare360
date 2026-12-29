package ma.upf.medicare.pharmacy.repository;

import ma.upf.medicare.pharmacy.entity.Lot;
import ma.upf.medicare.pharmacy.entity.Medicament;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@Testcontainers(disabledWithoutDocker = true)
class PharmacyRepositoryIT {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private MedicamentRepository medicamentRepository;

    @Autowired
    private LotRepository lotRepository;

    @Test
    void persisteRechercheEtCalculeStockPhysiqueAvecLotsExpires() {
        Medicament first = medicamentRepository.saveAndFlush(medicament("IT-MED-A", "Paracetamol"));
        Medicament second = medicamentRepository.saveAndFlush(medicament("IT-MED-B", "Ibuprofen"));

        assertThat(medicamentRepository.findByCode("IT-MED-A")).contains(first);
        assertThat(medicamentRepository.findByNomContainingIgnoreCase("para", org.springframework.data.domain.PageRequest.of(0, 10)))
            .extracting(Medicament::getCode).containsExactly("IT-MED-A");

        lotRepository.saveAndFlush(lot(first, "SAME-BATCH", 6, LocalDate.now().minusDays(1)));
        lotRepository.saveAndFlush(lot(first, "BATCH-2", 4, LocalDate.now().plusDays(30)));
        lotRepository.saveAndFlush(lot(second, "SAME-BATCH", 8, LocalDate.now().plusDays(30)));

        assertThat(lotRepository.findByMedicamentId(first.getId())).hasSize(2);
        assertThat(lotRepository.calculerStockTotal(first.getId())).isEqualTo(10L);
        assertThat(lotRepository.calculerStockTotal(second.getId())).isEqualTo(8L);
        assertThat(lotRepository.calculerStockTotal(999_999L)).isZero();
        assertThat(lotRepository.calculerStocksParMedicaments(List.of(first.getId(), second.getId())))
            .hasSize(2)
            .extracting(row -> ((Number) row[1]).longValue())
            .containsExactlyInAnyOrder(10L, 8L);
    }

    @Test
    void codeMedicamentEstUniqueEnBase() {
        medicamentRepository.saveAndFlush(medicament("IT-UNIQUE", "Produit 1"));
        assertThatThrownBy(() -> medicamentRepository.saveAndFlush(medicament("IT-UNIQUE", "Produit 2")))
            .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void numeroLotEstUniquePourUnMemeMedicament() {
        Medicament first = medicamentRepository.saveAndFlush(medicament("IT-LOT-A", "Produit A"));
        lotRepository.saveAndFlush(lot(first, "IT-BATCH", 1, LocalDate.now().plusDays(1)));

        assertThatThrownBy(() -> lotRepository.saveAndFlush(lot(first, "IT-BATCH", 2, LocalDate.now().plusDays(1))))
            .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void memeNumeroLotEstAutorisePourDeuxMedicamentsDifferents() {
        Medicament first = medicamentRepository.saveAndFlush(medicament("IT-LOT-A2", "Produit A"));
        Medicament second = medicamentRepository.saveAndFlush(medicament("IT-LOT-B2", "Produit B"));
        lotRepository.saveAndFlush(lot(first, "IT-BATCH", 1, LocalDate.now().plusDays(1)));
        assertThat(lotRepository.saveAndFlush(lot(second, "IT-BATCH", 2, LocalDate.now().plusDays(1))).getId())
            .isNotNull();
    }

    @Test
    void cleEtrangereDuLotEstObligatoire() {
        // Une référence non nulle franchit @NotNull et laisse PostgreSQL vérifier la FK.
        Medicament absent = medicamentRepository.getReferenceById(Long.MAX_VALUE);
        Lot orphan = lot(absent, "ORPHAN", 1, LocalDate.now().plusDays(1));
        assertThatThrownBy(() -> lotRepository.saveAndFlush(orphan))
            .isInstanceOf(DataIntegrityViolationException.class)
            .rootCause().isInstanceOfSatisfying(SQLException.class,
                cause -> assertThat(cause.getSQLState()).isEqualTo("23503"));
    }

    private Medicament medicament(String code, String nom) {
        Medicament medicament = new Medicament();
        medicament.setCode(code);
        medicament.setNom(nom);
        medicament.setDosage("500 mg");
        medicament.setForme("Comprimé");
        medicament.setPrixUnitaire(new BigDecimal("12.50"));
        medicament.setSeuilAlerte(3);
        return medicament;
    }

    private Lot lot(Medicament medicament, String numero, int quantite, LocalDate expiration) {
        Lot lot = new Lot();
        lot.setMedicament(medicament);
        lot.setNumeroLot(numero);
        lot.setQuantite(quantite);
        lot.setDateExpiration(expiration);
        return lot;
    }
}
