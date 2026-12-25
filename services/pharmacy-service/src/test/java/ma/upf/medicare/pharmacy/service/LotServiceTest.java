package ma.upf.medicare.pharmacy.service;

import ma.upf.medicare.pharmacy.dto.request.LotRequest;
import ma.upf.medicare.pharmacy.dto.response.LotResponse;
import ma.upf.medicare.pharmacy.entity.Lot;
import ma.upf.medicare.pharmacy.entity.Medicament;
import ma.upf.medicare.pharmacy.exception.BusinessException;
import ma.upf.medicare.pharmacy.exception.DuplicateResourceException;
import ma.upf.medicare.pharmacy.exception.ResourceNotFoundException;
import ma.upf.medicare.pharmacy.mapper.LotMapper;
import ma.upf.medicare.pharmacy.repository.LotRepository;
import ma.upf.medicare.pharmacy.repository.MedicamentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Field;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LotServiceTest {

    @Mock
    private LotRepository lotRepository;

    @Mock
    private MedicamentRepository medicamentRepository;

    private final LotMapper lotMapper = new LotMapper();

    private LotService lotService;

    @BeforeEach
    void setUp() {
        lotService = new LotService(lotRepository, medicamentRepository, lotMapper);
    }

    @Test
    void ajouterLot_succes() throws Exception {
        Medicament med = createMedicament(1L);
        LotRequest request = new LotRequest("LOT-001", LocalDate.of(2027, 6, 30), 100);
        when(medicamentRepository.findById(1L)).thenReturn(Optional.of(med));
        when(lotRepository.existsByMedicamentIdAndNumeroLot(1L, "LOT-001")).thenReturn(false);
        when(lotRepository.save(any(Lot.class))).thenAnswer(inv -> {
            Lot l = inv.getArgument(0);
            setId(l, 10L);
            return l;
        });

        LotResponse response = lotService.ajouterLot(1L, request);

        assertEquals(10L, response.id());
        assertEquals("LOT-001", response.numeroLot());
        assertEquals(100, response.quantite());
        assertEquals(1L, response.medicamentId());
    }

    @Test
    void ajouterLot_expire_doitEtreAccepteDansCatalogue() throws Exception {
        Medicament med = createMedicament(1L);
        LotRequest request = new LotRequest("LOT-EXP", LocalDate.of(2020, 1, 1), 10);
        when(medicamentRepository.findById(1L)).thenReturn(Optional.of(med));
        when(lotRepository.existsByMedicamentIdAndNumeroLot(1L, "LOT-EXP")).thenReturn(false);
        when(lotRepository.save(any(Lot.class))).thenAnswer(inv -> {
            Lot l = inv.getArgument(0);
            setId(l, 11L);
            return l;
        });

        LotResponse response = lotService.ajouterLot(1L, request);

        assertEquals(11L, response.id());
        assertEquals(LocalDate.of(2020, 1, 1), response.dateExpiration());
    }

    @Test
    void ajouterLot_medicamentInexistant_doitLeverResourceNotFoundException() {
        LotRequest request = new LotRequest("LOT-001", LocalDate.of(2027, 6, 30), 100);
        when(medicamentRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> lotService.ajouterLot(99L, request));
        verify(lotRepository, never()).save(any());
    }

    @Test
    void ajouterLot_numeroDejaUtilisePourCeMedicament_doitLeverDuplicateResourceException() throws Exception {
        Medicament med = createMedicament(1L);
        LotRequest request = new LotRequest("LOT-001", LocalDate.of(2027, 6, 30), 100);
        when(medicamentRepository.findById(1L)).thenReturn(Optional.of(med));
        when(lotRepository.existsByMedicamentIdAndNumeroLot(1L, "LOT-001")).thenReturn(true);

        assertThrows(DuplicateResourceException.class, () -> lotService.ajouterLot(1L, request));
        verify(lotRepository, never()).save(any());
    }

    @Test
    void ajouterLot_memeNumeroPourDeuxMedicamentsDifferents_succes() throws Exception {
        Medicament med2 = createMedicament(2L);
        LotRequest request = new LotRequest("LOT-001", LocalDate.of(2027, 6, 30), 50);
        when(medicamentRepository.findById(2L)).thenReturn(Optional.of(med2));
        when(lotRepository.existsByMedicamentIdAndNumeroLot(2L, "LOT-001")).thenReturn(false);
        when(lotRepository.save(any(Lot.class))).thenAnswer(inv -> {
            Lot l = inv.getArgument(0);
            setId(l, 20L);
            return l;
        });

        LotResponse response = lotService.ajouterLot(2L, request);

        assertEquals(20L, response.id());
        assertEquals(2L, response.medicamentId());
    }

    @Test
    void obtenirLot_succes() throws Exception {
        Medicament med = createMedicament(1L);
        Lot lot = createLot(10L, "LOT-001", 100, med);
        when(medicamentRepository.findById(1L)).thenReturn(Optional.of(med));
        when(lotRepository.findById(10L)).thenReturn(Optional.of(lot));

        LotResponse response = lotService.obtenirLot(1L, 10L);

        assertEquals(10L, response.id());
        assertEquals(1L, response.medicamentId());
    }

    @Test
    void obtenirLot_inexistant_doitLeverResourceNotFoundException() throws Exception {
        Medicament med = createMedicament(1L);
        when(medicamentRepository.findById(1L)).thenReturn(Optional.of(med));
        when(lotRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> lotService.obtenirLot(1L, 99L));
    }

    @Test
    void obtenirLot_appartenantAutreMedicament_doitLeverResourceNotFoundException() throws Exception {
        Medicament med1 = createMedicament(1L);
        Medicament med2 = createMedicament(2L);
        Lot lotMed2 = createLot(10L, "LOT-001", 100, med2);
        when(medicamentRepository.findById(1L)).thenReturn(Optional.of(med1));
        when(lotRepository.findById(10L)).thenReturn(Optional.of(lotMed2));

        assertThrows(ResourceNotFoundException.class, () -> lotService.obtenirLot(1L, 10L));
    }

    @Test
    void listerLots_succes() throws Exception {
        Medicament med = createMedicament(1L);
        Lot lot1 = createLot(10L, "LOT-001", 100, med);
        Lot lot2 = createLot(11L, "LOT-002", 200, med);
        when(medicamentRepository.findById(1L)).thenReturn(Optional.of(med));
        when(lotRepository.findByMedicamentId(1L)).thenReturn(List.of(lot1, lot2));

        List<LotResponse> lots = lotService.listerLots(1L);

        assertEquals(2, lots.size());
    }

    @Test
    void listerLots_listeVide() throws Exception {
        Medicament med = createMedicament(1L);
        when(medicamentRepository.findById(1L)).thenReturn(Optional.of(med));
        when(lotRepository.findByMedicamentId(1L)).thenReturn(List.of());

        List<LotResponse> lots = lotService.listerLots(1L);

        assertTrue(lots.isEmpty());
    }

    @Test
    void listerLots_medicamentInexistant_doitLeverResourceNotFoundException() {
        when(medicamentRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> lotService.listerLots(99L));
    }

    @Test
    void modifierLot_succesEtConserveMedicamentParent() throws Exception {
        Medicament med = createMedicament(1L);
        Lot lot = createLot(10L, "LOT-001", 100, med);
        LotRequest update = new LotRequest("LOT-001-MOD", LocalDate.of(2028, 1, 1), 80);
        when(medicamentRepository.findById(1L)).thenReturn(Optional.of(med));
        when(lotRepository.findById(10L)).thenReturn(Optional.of(lot));
        when(lotRepository.existsByMedicamentIdAndNumeroLotAndIdNot(1L, "LOT-001-MOD", 10L)).thenReturn(false);
        when(lotRepository.save(lot)).thenReturn(lot);

        LotResponse response = lotService.modifierLot(1L, 10L, update);

        assertEquals(10L, response.id());
        assertEquals(1L, response.medicamentId());
        assertEquals("LOT-001-MOD", response.numeroLot());
        assertEquals(80, response.quantite());
    }

    @Test
    void modifierLot_numeroEnConflit_doitLeverDuplicateResourceException() throws Exception {
        Medicament med = createMedicament(1L);
        Lot lot = createLot(10L, "LOT-001", 100, med);
        LotRequest update = new LotRequest("LOT-002", LocalDate.of(2028, 1, 1), 80);
        when(medicamentRepository.findById(1L)).thenReturn(Optional.of(med));
        when(lotRepository.findById(10L)).thenReturn(Optional.of(lot));
        when(lotRepository.existsByMedicamentIdAndNumeroLotAndIdNot(1L, "LOT-002", 10L)).thenReturn(true);

        assertThrows(DuplicateResourceException.class, () -> lotService.modifierLot(1L, 10L, update));
        verify(lotRepository, never()).save(any());
    }

    @Test
    void modifierLot_appartenantAutreMedicament_doitLeverResourceNotFoundException() throws Exception {
        Medicament med1 = createMedicament(1L);
        Medicament med2 = createMedicament(2L);
        Lot lotMed2 = createLot(10L, "LOT-001", 100, med2);
        LotRequest update = new LotRequest("LOT-001", LocalDate.of(2028, 1, 1), 80);
        when(medicamentRepository.findById(1L)).thenReturn(Optional.of(med1));
        when(lotRepository.findById(10L)).thenReturn(Optional.of(lotMed2));

        assertThrows(ResourceNotFoundException.class, () -> lotService.modifierLot(1L, 10L, update));
        verify(lotRepository, never()).save(any());
    }

    @Test
    void supprimerLot_epuise_succes() throws Exception {
        Medicament med = createMedicament(1L);
        Lot lot = createLot(10L, "LOT-001", 0, med);
        when(medicamentRepository.findById(1L)).thenReturn(Optional.of(med));
        when(lotRepository.findById(10L)).thenReturn(Optional.of(lot));

        lotService.supprimerLot(1L, 10L);

        verify(lotRepository).delete(lot);
    }

    @Test
    void supprimerLot_avecStock_doitLeverBusinessException() throws Exception {
        Medicament med = createMedicament(1L);
        Lot lot = createLot(10L, "LOT-001", 50, med);
        when(medicamentRepository.findById(1L)).thenReturn(Optional.of(med));
        when(lotRepository.findById(10L)).thenReturn(Optional.of(lot));

        assertThrows(BusinessException.class, () -> lotService.supprimerLot(1L, 10L));
        verify(lotRepository, never()).delete(any());
    }

    @Test
    void supprimerLot_appartenantAutreMedicament_doitLeverResourceNotFoundException() throws Exception {
        Medicament med1 = createMedicament(1L);
        Medicament med2 = createMedicament(2L);
        Lot lotMed2 = createLot(10L, "LOT-001", 0, med2);
        when(medicamentRepository.findById(1L)).thenReturn(Optional.of(med1));
        when(lotRepository.findById(10L)).thenReturn(Optional.of(lotMed2));

        assertThrows(ResourceNotFoundException.class, () -> lotService.supprimerLot(1L, 10L));
        verify(lotRepository, never()).delete(any());
    }

    private static Medicament createMedicament(Long id) throws Exception {
        Medicament m = new Medicament();
        setId(m, id);
        return m;
    }

    private static Lot createLot(Long id, String numeroLot, Integer quantite, Medicament med) throws Exception {
        Lot lot = new Lot();
        setId(lot, id);
        lot.setNumeroLot(numeroLot);
        lot.setDateExpiration(LocalDate.of(2027, 6, 30));
        lot.setQuantite(quantite);
        lot.setMedicament(med);
        return lot;
    }

    private static void setId(Object entity, Long id) throws Exception {
        Field idField = entity.getClass().getDeclaredField("id");
        idField.setAccessible(true);
        idField.set(entity, id);
    }
}
