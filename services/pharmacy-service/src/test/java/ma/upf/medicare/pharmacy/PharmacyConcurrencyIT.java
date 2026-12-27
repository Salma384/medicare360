package ma.upf.medicare.pharmacy;

import ma.upf.medicare.pharmacy.dto.request.LotRequest;
import ma.upf.medicare.pharmacy.dto.request.MedicamentRequest;
import ma.upf.medicare.pharmacy.dto.response.LotResponse;
import ma.upf.medicare.pharmacy.dto.response.MedicamentResponse;
import ma.upf.medicare.pharmacy.integration.OrdonnanceProvider;
import ma.upf.medicare.pharmacy.repository.DelivranceRepository;
import ma.upf.medicare.pharmacy.repository.LotRepository;
import ma.upf.medicare.pharmacy.service.DelivranceService;
import ma.upf.medicare.pharmacy.service.LotService;
import ma.upf.medicare.pharmacy.service.MedicamentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@SpringBootTest(properties = {
    "pharmacy.outbox.enabled=false",
    "pharmacy.alertes.scheduler.enabled=false"
})
@Testcontainers
class PharmacyConcurrencyIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private MedicamentService medicamentService;

    @Autowired
    private LotService lotService;

    @Autowired
    private DelivranceService delivranceService;

    @Autowired
    private LotRepository lotRepository;

    @Autowired
    private DelivranceRepository delivranceRepository;

    @MockitoBean
    private OrdonnanceProvider ordonnanceProvider;

    @Test
    void stockInitial_pasDeDoubleComptage() {
        MedicamentResponse med = medicamentService.creerMedicament(new MedicamentRequest(
            "CONC-INIT-" + System.nanoTime(), "Amoxicilline", "Gélule", "500mg", BigDecimal.TEN, 5));
        LotResponse lot = lotService.ajouterLot(med.id(), new LotRequest("LOT-INIT-30", LocalDate.now().plusMonths(6), 30));
        assertEquals(30, lot.quantite());
        assertEquals(30, lotRepository.findById(lot.id()).orElseThrow().getQuantite());
    }

    @Test
    void deuxDelivrancesConcurrentes_uneSeuleReussit_stockFinal2() throws Exception {
        MedicamentResponse med = medicamentService.creerMedicament(new MedicamentRequest(
            "CONC-1-" + System.nanoTime(), "Paracétamol", "Comprimé", "500mg", BigDecimal.TEN, 2));
        LotResponse lot = lotService.ajouterLot(med.id(), new LotRequest("LOT-C1", LocalDate.now().plusMonths(6), 10));

        when(ordonnanceProvider.trouverParReference("ORD-C1-A")).thenReturn(Optional.of(
            new OrdonnanceProvider.Ordonnance("ORD-C1-A", "PAT-1", "VALIDEE", List.of(new OrdonnanceProvider.LignePrescrite(med.id(), 8)))));
        when(ordonnanceProvider.trouverParReference("ORD-C1-B")).thenReturn(Optional.of(
            new OrdonnanceProvider.Ordonnance("ORD-C1-B", "PAT-2", "VALIDEE", List.of(new OrdonnanceProvider.LignePrescrite(med.id(), 8)))));

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch latch = new CountDownLatch(1);
        AtomicInteger succes = new AtomicInteger();
        AtomicInteger echecs = new AtomicInteger();

        Future<?> f1 = pool.submit(() -> {
            latch.await();
            try {
                delivranceService.delivrerOrdonnance("ORD-C1-A", "key-c1-a-" + System.nanoTime());
                succes.incrementAndGet();
            } catch (Exception e) {
                echecs.incrementAndGet();
            }
            return null;
        });
        Future<?> f2 = pool.submit(() -> {
            latch.await();
            try {
                delivranceService.delivrerOrdonnance("ORD-C1-B", "key-c1-b-" + System.nanoTime());
                succes.incrementAndGet();
            } catch (Exception e) {
                echecs.incrementAndGet();
            }
            return null;
        });

        latch.countDown();
        f1.get(15, TimeUnit.SECONDS);
        f2.get(15, TimeUnit.SECONDS);
        pool.shutdown();

        assertEquals(1, succes.get());
        assertEquals(1, echecs.get());
        assertEquals(2, lotRepository.findById(lot.id()).orElseThrow().getQuantite());
    }
}
