package ma.upf.medicare.pharmacy.mapper;

import ma.upf.medicare.pharmacy.dto.request.LotRequest;
import ma.upf.medicare.pharmacy.dto.request.MedicamentRequest;
import ma.upf.medicare.pharmacy.dto.response.LotResponse;
import ma.upf.medicare.pharmacy.dto.response.MedicamentResponse;
import ma.upf.medicare.pharmacy.entity.Lot;
import ma.upf.medicare.pharmacy.entity.Medicament;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

class MapperTest {

    private final MedicamentMapper medicamentMapper = new MedicamentMapper();
    private final LotMapper lotMapper = new LotMapper();

    @Test
    void medicamentMapper_toEntityEtToResponse() throws Exception {
        MedicamentRequest request = new MedicamentRequest(
            "MED-001",
            "Paracétamol",
            "500 mg",
            "Comprimé",
            new BigDecimal("2.50"),
            50
        );

        Medicament entity = medicamentMapper.toEntity(request);
        assertNull(entity.getId());
        assertEquals("MED-001", entity.getCode());
        assertEquals("Paracétamol", entity.getNom());
        assertEquals("500 mg", entity.getDosage());
        assertEquals("Comprimé", entity.getForme());
        assertEquals(new BigDecimal("2.50"), entity.getPrixUnitaire());
        assertEquals(50, entity.getSeuilAlerte());

        setId(entity, 10L);
        MedicamentResponse response = medicamentMapper.toResponse(entity, 500L);
        assertEquals(10L, response.id());
        assertEquals("MED-001", response.code());
        assertEquals(500L, response.stockTotal());
    }

    @Test
    void medicamentMapper_updateEntityConserveId() throws Exception {
        Medicament existing = new Medicament();
        setId(existing, 42L);
        existing.setCode("OLD");

        MedicamentRequest update = new MedicamentRequest(
            "MED-002",
            "Ibuprofène",
            "400 mg",
            "Gélule",
            new BigDecimal("15.00"),
            20
        );

        medicamentMapper.updateEntity(existing, update);
        assertEquals(42L, existing.getId());
        assertEquals("MED-002", existing.getCode());
        assertEquals("Ibuprofène", existing.getNom());
    }

    @Test
    void lotMapper_toEntityUpdateEtToResponseConserventIdEtMedicament() throws Exception {
        Medicament medicament = new Medicament();
        setId(medicament, 7L);

        LotRequest createRequest = new LotRequest(
            "LOT-001",
            LocalDate.of(2027, 6, 30),
            100
        );

        Lot lot = lotMapper.toEntity(createRequest, medicament);
        assertNull(lot.getId());
        assertSame(medicament, lot.getMedicament());
        assertEquals("LOT-001", lot.getNumeroLot());

        setId(lot, 99L);
        LotRequest updateRequest = new LotRequest(
            "LOT-001-REV",
            LocalDate.of(2028, 1, 15),
            80
        );
        lotMapper.updateEntity(lot, updateRequest);

        assertEquals(99L, lot.getId());
        assertSame(medicament, lot.getMedicament());
        assertEquals("LOT-001-REV", lot.getNumeroLot());
        assertEquals(80, lot.getQuantite());

        LotResponse response = lotMapper.toResponse(lot);
        assertEquals(99L, response.id());
        assertEquals("LOT-001-REV", response.numeroLot());
        assertEquals(LocalDate.of(2028, 1, 15), response.dateExpiration());
        assertEquals(80, response.quantite());
        assertEquals(7L, response.medicamentId());
    }

    private static void setId(Object entity, Long id) throws Exception {
        Field idField = entity.getClass().getDeclaredField("id");
        idField.setAccessible(true);
        idField.set(entity, id);
    }
}
