package ma.upf.medicare.pharmacy.service;

import ma.upf.medicare.pharmacy.dto.request.MedicamentRequest;
import ma.upf.medicare.pharmacy.dto.response.MedicamentResponse;
import ma.upf.medicare.pharmacy.entity.Medicament;
import ma.upf.medicare.pharmacy.exception.BusinessException;
import ma.upf.medicare.pharmacy.exception.DuplicateResourceException;
import ma.upf.medicare.pharmacy.exception.ResourceNotFoundException;
import ma.upf.medicare.pharmacy.mapper.MedicamentMapper;
import ma.upf.medicare.pharmacy.repository.*;
import ma.upf.medicare.pharmacy.repository.MedicamentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MedicamentServiceTest {

    @Mock
    private MedicamentRepository medicamentRepository;

    @Mock
    private LotRepository lotRepository;

    private final MedicamentMapper medicamentMapper = new MedicamentMapper();

    private MedicamentService medicamentService;


    @Mock private MouvementStockRepository mouvements;
    @Mock private AlerteStockRepository alertes;
    @Mock private PropositionCommandeRepository propositions;
    @Mock private DelivranceRepository delivrances;
    @Mock private AlerteService alerteService;

    @BeforeEach
    void setUp() {
        medicamentService = new MedicamentService(medicamentRepository, lotRepository, medicamentMapper, mouvements, alertes, propositions, delivrances, alerteService);
    }

    @Test
    void creerMedicament_succes() throws Exception {
        MedicamentRequest request = createRequest("MED-001", "Paracétamol");
        when(medicamentRepository.existsByCode("MED-001")).thenReturn(false);
        when(medicamentRepository.save(any(Medicament.class))).thenAnswer(inv -> {
            Medicament m = inv.getArgument(0);
            setId(m, 1L);
            return m;
        });

        MedicamentResponse response = medicamentService.creerMedicament(request);

        assertEquals(1L, response.id());
        assertEquals("MED-001", response.code());
        assertEquals(0L, response.stockTotal());
        verify(medicamentRepository).save(any(Medicament.class));
    }

    @Test
    void creerMedicament_codeExistant_doitLeverDuplicateResourceException() {
        MedicamentRequest request = createRequest("MED-001", "Paracétamol");
        when(medicamentRepository.existsByCode("MED-001")).thenReturn(true);

        assertThrows(DuplicateResourceException.class, () -> medicamentService.creerMedicament(request));
        verify(medicamentRepository, never()).save(any());
    }

    @Test
    void obtenirMedicament_existantAvecStock() throws Exception {
        Medicament med = createEntity(1L, "MED-001", "Paracétamol");
        when(medicamentRepository.findById(1L)).thenReturn(Optional.of(med));
        when(lotRepository.calculerStockTotal(1L)).thenReturn(350L);

        MedicamentResponse response = medicamentService.obtenirMedicament(1L);

        assertEquals(1L, response.id());
        assertEquals(350L, response.stockTotal());
    }

    @Test
    void obtenirMedicament_sansLots_stockZero() throws Exception {
        Medicament med = createEntity(1L, "MED-001", "Paracétamol");
        when(medicamentRepository.findById(1L)).thenReturn(Optional.of(med));
        when(lotRepository.calculerStockTotal(1L)).thenReturn(0L);

        MedicamentResponse response = medicamentService.obtenirMedicament(1L);

        assertEquals(0L, response.stockTotal());
    }

    @Test
    void obtenirMedicament_inexistant_doitLeverResourceNotFoundException() {
        when(medicamentRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> medicamentService.obtenirMedicament(99L));
    }

    @Test
    void obtenirMedicamentParCode_existant() throws Exception {
        Medicament med = createEntity(2L, "MED-002", "Ibuprofène");
        when(medicamentRepository.findByCode("MED-002")).thenReturn(Optional.of(med));
        when(lotRepository.calculerStockTotal(2L)).thenReturn(120L);

        MedicamentResponse response = medicamentService.obtenirMedicamentParCode("MED-002");

        assertEquals(2L, response.id());
        assertEquals("MED-002", response.code());
        assertEquals(120L, response.stockTotal());
    }

    @Test
    void obtenirMedicamentParCode_inexistant_doitLeverResourceNotFoundException() {
        when(medicamentRepository.findByCode("INCONNU")).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> medicamentService.obtenirMedicamentParCode("INCONNU"));
    }

    @Test
    void listerMedicaments_sansRecherche_doitUtiliserFindAllEtCalculerStocksEnLot() throws Exception {
        Medicament m1 = createEntity(1L, "MED-001", "Paracétamol");
        Medicament m2 = createEntity(2L, "MED-002", "Ibuprofène");
        Pageable pageable = PageRequest.of(0, 10);
        when(medicamentRepository.findAll(pageable)).thenReturn(new PageImpl<>(List.of(m1, m2), pageable, 2));
        when(lotRepository.calculerStocksParMedicaments(List.of(1L, 2L)))
            .thenReturn(List.<Object[]>of(new Object[]{1L, 350L}));

        Page<MedicamentResponse> page = medicamentService.listerMedicaments("  ", pageable);

        assertEquals(2, page.getTotalElements());
        assertEquals(350L, page.getContent().get(0).stockTotal());
        assertEquals(0L, page.getContent().get(1).stockTotal());
        verify(medicamentRepository, never()).findByNomContainingIgnoreCase(any(), any());
    }

    @Test
    void listerMedicaments_avecRecherche_doitUtiliserFindByNomContainingIgnoreCase() throws Exception {
        Medicament m1 = createEntity(1L, "MED-001", "Paracétamol");
        Pageable pageable = PageRequest.of(0, 10);
        when(medicamentRepository.findByNomContainingIgnoreCase("para", pageable))
            .thenReturn(new PageImpl<>(List.of(m1), pageable, 1));
        when(lotRepository.calculerStocksParMedicaments(List.of(1L)))
            .thenReturn(List.<Object[]>of(new Object[]{1L, 100L}));

        Page<MedicamentResponse> page = medicamentService.listerMedicaments(" para ", pageable);

        assertEquals(1, page.getTotalElements());
        assertEquals(100L, page.getContent().get(0).stockTotal());
    }

    @Test
    void modifierMedicament_succes() throws Exception {
        Medicament existing = createEntity(1L, "MED-001", "Paracétamol");
        MedicamentRequest update = createRequest("MED-001-NEW", "Paracétamol Forte");
        when(medicamentRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(medicamentRepository.existsByCodeAndIdNot("MED-001-NEW", 1L)).thenReturn(false);
        when(medicamentRepository.save(existing)).thenReturn(existing);
        when(lotRepository.calculerStockTotal(1L)).thenReturn(50L);

        MedicamentResponse response = medicamentService.modifierMedicament(1L, update);

        assertEquals(1L, response.id());
        assertEquals("MED-001-NEW", response.code());
        assertEquals("Paracétamol Forte", response.nom());
        assertEquals(50L, response.stockTotal());
    }

    @Test
    void modifierMedicament_codeEnConflit_doitLeverDuplicateResourceException() throws Exception {
        Medicament existing = createEntity(1L, "MED-001", "Paracétamol");
        MedicamentRequest update = createRequest("MED-002", "Paracétamol");
        when(medicamentRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(medicamentRepository.existsByCodeAndIdNot("MED-002", 1L)).thenReturn(true);

        assertThrows(DuplicateResourceException.class, () -> medicamentService.modifierMedicament(1L, update));
        verify(medicamentRepository, never()).save(any());
    }

    @Test
    void modifierMedicament_inexistant_doitLeverResourceNotFoundException() {
        when(medicamentRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
            () -> medicamentService.modifierMedicament(99L, createRequest("MED-099", "Test")));
        verify(medicamentRepository, never()).save(any());
    }

    @Test
    void supprimerMedicament_sansLots_succes() throws Exception {
        Medicament existing = createEntity(1L, "MED-001", "Paracétamol");
        when(medicamentRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(existing));
        when(lotRepository.existsByMedicamentId(1L)).thenReturn(false);

        medicamentService.supprimerMedicament(1L);

        verify(medicamentRepository).delete(existing);
    }

    @Test
    void supprimerMedicament_avecLots_doitLeverBusinessException() throws Exception {
        Medicament existing = createEntity(1L, "MED-001", "Paracétamol");
        when(medicamentRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(existing));
        when(lotRepository.existsByMedicamentId(1L)).thenReturn(true);

        assertThrows(BusinessException.class, () -> medicamentService.supprimerMedicament(1L));
        verify(medicamentRepository, never()).delete(any());
    }

    @Test
    void supprimerMedicament_inexistant_doitLeverResourceNotFoundException() {
        when(medicamentRepository.findByIdForUpdate(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> medicamentService.supprimerMedicament(99L));
        verify(medicamentRepository, never()).delete(any());
    }

    private static MedicamentRequest createRequest(String code, String nom) {
        return new MedicamentRequest(code, nom, "500 mg", "Comprimé", new BigDecimal("2.50"), 50);
    }

    private static Medicament createEntity(Long id, String code, String nom) throws Exception {
        Medicament m = new Medicament();
        setId(m, id);
        m.setCode(code);
        m.setNom(nom);
        m.setDosage("500 mg");
        m.setForme("Comprimé");
        m.setPrixUnitaire(new BigDecimal("2.50"));
        m.setSeuilAlerte(50);
        return m;
    }

    private static void setId(Object entity, Long id) throws Exception {
        Field idField = entity.getClass().getDeclaredField("id");
        idField.setAccessible(true);
        idField.set(entity, id);
    }
}
