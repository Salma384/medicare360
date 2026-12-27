package ma.upf.medicare.pharmacy.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import ma.upf.medicare.pharmacy.entity.*;
import ma.upf.medicare.pharmacy.enums.*;
import ma.upf.medicare.pharmacy.exception.BusinessException;
import ma.upf.medicare.pharmacy.integration.OrdonnanceProvider;
import ma.upf.medicare.pharmacy.repository.*;
import ma.upf.medicare.pharmacy.scheduler.AlerteScheduler;
import org.junit.jupiter.api.*;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** Tests unitaires des services réels. Le marqueur transactionnel ne simule aucun rollback SQL. */
class RM04Test {
    private final Clock clock = Clock.fixed(Instant.parse("2026-12-26T12:00:00Z"), ZoneOffset.UTC);
    private final MedicamentRepository medicines = mock(MedicamentRepository.class);
    private final LotRepository lots = mock(LotRepository.class);
    private final AlerteStockRepository alerts = mock(AlerteStockRepository.class);
    private final PropositionCommandeRepository proposals = mock(PropositionCommandeRepository.class);
    private final OutboxEventRepository outbox = mock(OutboxEventRepository.class);
    private final MouvementStockRepository movements = mock(MouvementStockRepository.class);
    private final DelivranceRepository deliveries = mock(DelivranceRepository.class);
    private final OrdonnanceProvider provider = mock(OrdonnanceProvider.class);
    private final List<Lot> inventory = new ArrayList<>();
    private final List<AlerteStock> episodes = new ArrayList<>();
    private final List<PropositionCommandeFournisseur> orders = new ArrayList<>();
    private final List<OutboxEvent> events = new ArrayList<>();
    private Medicament medicine;
    private AlerteService alertService;
    private StockMovementService stockService;
    private DelivranceService deliveryService;

    @BeforeEach void setup() {
        medicine = new Medicament();
        ReflectionTestUtils.setField(medicine, "id", 1L);
        medicine.setSeuilAlerte(20);
        medicine.setPrixUnitaire(new BigDecimal("2.50"));
        alertService = new AlerteService(alerts, proposals, outbox, lots, medicines, clock);
        stockService = new StockMovementService(medicines, lots, movements, alertService, clock);
        deliveryService = new DelivranceService(provider, deliveries, medicines, lots, stockService, alertService, clock);
        when(medicines.findByIdForUpdate(1L)).thenReturn(Optional.of(medicine));
        when(lots.findByMedicamentId(1L)).thenAnswer(i -> List.copyOf(inventory));
        when(lots.calculerStockDisponible(eq(1L), any())).thenAnswer(i -> available());
        when(lots.findLotsDisponiblesForUpdate(eq(1L), any())).thenAnswer(i -> inventory.stream()
            .filter(l -> l.getQuantite() > 0 && l.getDateExpiration().isAfter(today()))
            .sorted(Comparator.comparing(Lot::getDateExpiration).thenComparing(Lot::getId)).toList());
        when(alerts.findActiveForMedicamentForUpdate(eq(1L), eq(TypeAlerte.STOCK_FAIBLE), anyList()))
            .thenAnswer(i -> episodes.stream().filter(a -> a.getType() == TypeAlerte.STOCK_FAIBLE
                && a.getStatut() != StatutAlerte.RESOLUE).findFirst());
        when(alerts.save(any())).thenAnswer(i -> remember(i.getArgument(0)));
        when(alerts.saveAndFlush(any())).thenAnswer(i -> remember(i.getArgument(0)));
        when(proposals.save(any())).thenAnswer(i -> { orders.add(i.getArgument(0)); return i.getArgument(0); });
        when(outbox.save(any())).thenAnswer(i -> { events.add(i.getArgument(0)); return i.getArgument(0); });
        when(movements.save(any())).thenAnswer(i -> i.getArgument(0));
        when(deliveries.saveAndFlush(any())).thenAnswer(i -> {
            Delivrance d = i.getArgument(0); ReflectionTestUtils.setField(d, "id", 1L); return d;
        });
    }

    @AfterEach void clearTransactionMarker() { TransactionSynchronizationManager.clear(); }
    private LocalDate today() { return LocalDate.now(clock); }
    private long available() { return inventory.stream().filter(l -> l.getDateExpiration().isAfter(today()))
        .mapToLong(Lot::getQuantite).sum(); }
    private AlerteStock remember(AlerteStock a) {
        ReflectionTestUtils.setField(a, "id", (long) episodes.size() + 1);
        episodes.add(a); return a;
    }
    private Lot lot(long id, int quantity, int days) {
        Lot l = new Lot(); ReflectionTestUtils.setField(l, "id", id);
        l.setMedicament(medicine); l.setNumeroLot("LOT-" + id);
        l.setQuantite(quantity); l.setDateExpiration(today().plusDays(days)); inventory.add(l);
        when(lots.findById(id)).thenReturn(Optional.of(l));
        when(lots.findByIdAndMedicamentIdForUpdate(id, 1L)).thenReturn(Optional.of(l));
        return l;
    }
    private Delivrance deliver(int quantity) {
        when(provider.trouverParReference("ORD")).thenReturn(Optional.of(new OrdonnanceProvider.Ordonnance(
            "ORD", "PATIENT-FICTIF", "VALIDEE", List.of(new OrdonnanceProvider.LignePrescrite(1L, quantity)))));
        TransactionSynchronizationManager.setActualTransactionActive(true);
        return deliveryService.delivrerOrdonnance("ORD", "KEY");
    }
    private void assertProposal40() {
        assertEquals(1, orders.size()); assertEquals(40, orders.getFirst().getQuantiteProposee());
        assertSame(medicine, orders.getFirst().getMedicament());
        assertEquals(TypeAlerte.STOCK_FAIBLE, orders.getFirst().getAlerte().getType());
        assertEquals(StatutAlerte.ACTIVE, orders.getFirst().getAlerte().getStatut());
    }

    @Test void franchissement65Vers15Propose40() {
        Lot l = lot(10, 65, 40); deliver(50);
        assertEquals(15, l.getQuantite()); assertProposal40();
        assertEquals(15L, orders.getFirst().getAlerte().getStockConstate());
        verify(movements).save(argThat(m -> m.getType() == TypeMouvement.SORTIE
            && m.getQuantiteAvant() == 65 && m.getQuantiteApres() == 15));
    }
    @Test void stockEgalAuSeuilSansProposition() {
        lot(10, 65, 40); deliver(45); assertEquals(20, available());
        verify(proposals, never()).save(any()); verify(outbox, never()).save(any());
    }
    @Test void nouvelleSortieSousSeuilSansDoublon() {
        Lot l = lot(10, 65, 40); deliver(50);
        stockService.enregistrerSortieInterne(1L, 10L, 5, "SECOND",
            new Delivrance("ORD2", "KEY2", null, null));
        alertService.detecterFranchissementSeuil(1L, 15, 10, "ORD2");
        assertEquals(10, l.getQuantite()); assertProposal40(); assertEquals(1, events.size());
    }
    @Test void reapprovisionnementResoutAlerteSansProposition() {
        Lot l = lot(10, 15, 40); alertService.reevaluerStock(1L);
        stockService.enregistrerEntree(1L, 10L, 40, "Réception", "ENTRY");
        assertEquals(55, l.getQuantite()); assertEquals(StatutAlerte.RESOLUE, episodes.getFirst().getStatut());
        verify(proposals, never()).save(any());
    }
    @Test void nouveauFranchissementCreeNouvelEpisode() {
        Lot l = lot(10, 65, 40); deliver(50);
        AlerteStock old = episodes.getFirst();
        stockService.enregistrerEntree(1L, 10L, 40, "Réception", "ENTRY");
        stockService.enregistrerSortieInterne(1L, 10L, 40, "SECOND", new Delivrance("ORD2", "KEY2", null, null));
        alertService.detecterFranchissementSeuil(1L, 55, 15, "ORD2");
        assertEquals(15, l.getQuantite()); assertEquals(StatutAlerte.RESOLUE, old.getStatut());
        assertEquals(2, orders.size()); assertNotSame(old, orders.get(1).getAlerte());
    }
    @Test void lotsPerimesEtExpirantAujourdHuiRefuses() {
        Lot past = lot(10, 100, -1); Lot sameDay = lot(11, 100, 0);
        TransactionSynchronizationManager.setActualTransactionActive(true);
        for (Lot l : List.of(past, sameDay)) {
            BusinessException error = assertThrows(BusinessException.class, () ->
                stockService.enregistrerSortieInterne(1L, l.getId(), 1, "EXP",
                    new Delivrance("ORD", "KEY", null, null)));
            assertTrue(error.getMessage().contains("périmé")); assertEquals(100, l.getQuantite());
        }
        verify(movements, never()).save(any()); verify(proposals, never()).save(any());
    }
    @Test void seuilNulSansProposition() {
        medicine.setSeuilAlerte(0); lot(10, 10, 40); deliver(10);
        assertEquals(0, available()); verify(proposals, never()).save(any());
    }
    @Test void delivranceInsuffisanteSansSortieNiProposition() {
        Lot l = lot(10, 10, 40);
        assertThrows(BusinessException.class, () -> deliver(11));
        assertEquals(10, l.getQuantite()); verify(movements, never()).save(any());
        verify(deliveries, never()).saveAndFlush(any()); verify(alerts, never()).saveAndFlush(any());
        verify(proposals, never()).save(any()); verify(outbox, never()).save(any());
    }
    @Test void plusieursAllocationsUneSeuleProposition() {
        Lot a = lot(10, 20, 10); Lot b = lot(11, 45, 40);
        Delivrance d = deliver(50);
        assertEquals(0, a.getQuantite()); assertEquals(15, b.getQuantite());
        assertEquals(2, d.getLignes().getFirst().getAllocations().size());
        verify(movements, times(2)).save(any()); assertProposal40();
    }
    @Test void outboxPayloadMetierSansDoublonPourEpisode() throws Exception {
        lot(10, 65, 40); deliver(50);
        alertService.detecterFranchissementSeuil(1L, 15, 10, "ORD2");
        assertEquals(1, events.size()); OutboxEvent e = events.getFirst();
        assertNotNull(UUID.fromString(e.getEventId())); assertEquals("StockFaibleDetecte", e.getEventType());
        assertEquals("stock.alerts", e.getDestination()); assertEquals("ORD", e.getCorrelationId());
        assertEquals(StatutOutbox.EN_ATTENTE, e.getStatut());
        var payload = new ObjectMapper().readTree(e.getPayloadJson());
        assertEquals(1, payload.get("medicamentId").asLong());
        assertEquals(15, payload.get("stockDisponible").asLong());
        assertEquals(20, payload.get("seuil").asInt());
        assertEquals(40, payload.get("quantiteProposee").asInt());
    }
    @Test void ajustementSousSeuilAlerteGeneraleSansProposition() {
        Lot l = lot(10, 55, 40);
        stockService.enregistrerAjustement(1L, 10L, 10, "Inventaire", "ADJUST");
        assertEquals(10, l.getQuantite()); assertEquals(TypeAlerte.STOCK_FAIBLE, episodes.getFirst().getType());
        verify(proposals, never()).save(any());
    }
    @Test void repetitionMemeFranchissementNeDupliquePasEpisode() {
        when(proposals.findByAlerteId(any())).thenAnswer(i -> orders.stream().filter(p -> Objects.equals(p.getAlerte().getId(), i.getArgument(0))).findFirst());
        alertService.detecterFranchissementSeuil(1L, 65, 15, "ORD");
        alertService.detecterFranchissementSeuil(1L, 65, 15, "ORD");
        assertEquals(1, episodes.size());
        assertEquals(1, orders.size());
        assertEquals(1, events.size());
    }
    @Test void schedulerStockFaibleSansProposition() {
        when(medicines.findIdsAfter(isNull(), any())).thenReturn(List.of(1L));
        new AlerteScheduler(alertService, medicines, 100).detecterPeremptions();
        assertEquals(1, episodes.size()); assertEquals(0L, episodes.getFirst().getStockConstate());
        verify(proposals, never()).save(any()); verify(movements, never()).save(any());
    }
}
