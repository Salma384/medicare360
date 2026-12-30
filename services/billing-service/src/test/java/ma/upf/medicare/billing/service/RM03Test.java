package ma.upf.medicare.billing.service;

import ma.upf.medicare.billing.entity.Facture;
import ma.upf.medicare.billing.enums.StatutFacture;
import ma.upf.medicare.billing.integration.MutuelleClient;
import ma.upf.medicare.billing.repository.FactureRepository;
import ma.upf.medicare.billing.scheduler.MutuelleRetryScheduler;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RM03Test {

    @Mock
    private FactureRepository factures;

    @Mock
    private MutuelleClient mutuelleClient;

    @Test
    void remboursementNormal_statutEmise() {
        when(factures.findByReferenceOperation("OP-1")).thenReturn(Optional.empty());
        when(mutuelleClient.calculerRemboursement("PAT-1", "PREMIUM", new BigDecimal("100.00"), "OP-1"))
            .thenReturn(new MutuelleClient.Remboursement(new BigDecimal("80.00"), new BigDecimal("20.00")));
        when(factures.save(any())).thenAnswer(i -> i.getArgument(0));

        FactureService service = new FactureService(factures, mutuelleClient);
        Facture f = service.genererFacture("OP-1", "PAT-1", "PREMIUM", new BigDecimal("100.00"));

        assertEquals(StatutFacture.EMISE, f.getStatut());
        assertEquals(new BigDecimal("80.00"), f.getPartMutuelle());
        assertEquals(new BigDecimal("20.00"), f.getPartPatient());
    }

    @Test
    void soapIndisponible_statutEnAttenteMutuelle() {
        when(factures.findByReferenceOperation("OP-2")).thenReturn(Optional.empty());
        when(mutuelleClient.calculerRemboursement("PAT-1", "PREMIUM", new BigDecimal("100.00"), "OP-2"))
            .thenThrow(new RuntimeException("SOAP timeout"));
        when(factures.save(any())).thenAnswer(i -> i.getArgument(0));

        FactureService service = new FactureService(factures, mutuelleClient);
        Facture f = service.genererFacture("OP-2", "PAT-1", "PREMIUM", new BigDecimal("100.00"));

        assertEquals(StatutFacture.EN_ATTENTE_MUTUELLE, f.getStatut());
        assertEquals(new BigDecimal("100.00"), f.getPartPatient());
    }

    @Test
    void repriseAutomatiqueApresRetablissementSoap_recalculeFacture() {
        Facture enAttente = new Facture("OP-RETRY", "PAT-1", new BigDecimal("200.00"),
            BigDecimal.ZERO, new BigDecimal("200.00"), StatutFacture.EN_ATTENTE_MUTUELLE);
        when(factures.findByStatut(StatutFacture.EN_ATTENTE_MUTUELLE)).thenReturn(List.of(enAttente));
        when(mutuelleClient.calculerRemboursement("PAT-1", "STANDARD", new BigDecimal("200.00"), "OP-RETRY"))
            .thenReturn(new MutuelleClient.Remboursement(new BigDecimal("140.00"), new BigDecimal("60.00")));
        when(factures.save(any())).thenAnswer(i -> i.getArgument(0));

        MutuelleRetryScheduler scheduler = new MutuelleRetryScheduler(factures, mutuelleClient);
        scheduler.recalculerFacturesEnAttente();

        assertEquals(StatutFacture.EMISE, enAttente.getStatut());
        assertEquals(new BigDecimal("140.00"), enAttente.getPartMutuelle());
        assertEquals(new BigDecimal("60.00"), enAttente.getPartPatient());
    }

    @Test
    void paiementPartielEtTotal_metAJourStatut() {
        Facture f = new Facture("OP-PAY", "PAT-1", new BigDecimal("100.00"),
            new BigDecimal("50.00"), new BigDecimal("50.00"), StatutFacture.EMISE);
        when(factures.findByIdForUpdate(1L)).thenReturn(Optional.of(f));
        when(factures.save(any())).thenAnswer(i -> i.getArgument(0));

        FactureService service = new FactureService(factures, mutuelleClient);
        service.enregistrerPaiement(1L, new BigDecimal("20.00"));
        assertEquals(StatutFacture.PARTIELLEMENT_PAYEE, f.getStatut());

        service.enregistrerPaiement(1L, new BigDecimal("30.00"));
        assertEquals(StatutFacture.PAYEE, f.getStatut());
    }

    @Test
    void surpaiement_leveException() {
        Facture f = new Facture("OP-OVER", "PAT-1", new BigDecimal("100.00"),
            new BigDecimal("50.00"), new BigDecimal("50.00"), StatutFacture.EMISE);
        when(factures.findByIdForUpdate(1L)).thenReturn(Optional.of(f));

        FactureService service = new FactureService(factures, mutuelleClient);
        assertThrows(IllegalArgumentException.class, () -> service.enregistrerPaiement(1L, new BigDecimal("60.00")));
    }

    @Test
    void idempotence_memeReferenceOperation_retourneFactureExistante() {
        Facture existante = new Facture("OP-IDEM", "PAT-1", new BigDecimal("100.00"),
            new BigDecimal("70.00"), new BigDecimal("30.00"), StatutFacture.EMISE);
        when(factures.findByReferenceOperation("OP-IDEM")).thenReturn(Optional.of(existante));

        FactureService service = new FactureService(factures, mutuelleClient);
        Facture res = service.genererFacture("OP-IDEM", "PAT-1", "STANDARD", new BigDecimal("100.00"));

        assertSame(existante, res);
        verifyNoInteractions(mutuelleClient);
    }
}
