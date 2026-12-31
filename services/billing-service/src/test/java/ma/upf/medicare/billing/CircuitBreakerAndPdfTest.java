package ma.upf.medicare.billing;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import jakarta.xml.ws.Endpoint;
import ma.upf.medicare.billing.entity.Facture;
import ma.upf.medicare.billing.enums.ModePaiement;
import ma.upf.medicare.billing.enums.StatutFacture;
import ma.upf.medicare.billing.integration.SoapMutuelleClient;
import ma.upf.medicare.billing.service.FacturePdfService;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CircuitBreakerAndPdfTest {

    @Test
    void circuitBreaker_transitionsClosedOpenHalfOpenClosed() throws Exception {
        String url = "http://127.0.0.1:18089/ws/mutuelle";
        SoapMutuelleClient client = new SoapMutuelleClient(url, 500, 500, 50f, 2, 300, 1);
        CircuitBreaker cb = client.getCircuitBreaker();
        assertThat(cb.getState()).isEqualTo(CircuitBreaker.State.CLOSED);

        // 2 échecs consécutifs -> ouverture du circuit
        for (int i = 0; i < 2; i++) {
            final int idx = i;
            assertThatThrownBy(() -> client.calculerRemboursement("PAT-CB", "PREMIUM", new BigDecimal("100.00"), "OP-CB-" + idx))
                .isInstanceOf(IllegalStateException.class);
        }
        assertThat(cb.getState()).isEqualTo(CircuitBreaker.State.OPEN);

        // Appel bloqué immédiatement quand OPEN
        assertThatThrownBy(() -> client.calculerRemboursement("PAT-CB", "PREMIUM", new BigDecimal("100.00"), "OP-CB-BLOCKED"))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("OUVERT");

        // Attente expiration waitDurationInOpenState -> HALF_OPEN puis CLOSED après succès
        Thread.sleep(350);
        Endpoint ep = Endpoint.publish(url, new BillingIntegrationIT.TestMutuelleEndpoint());
        try {
            var remb = client.calculerRemboursement("PAT-CB", "PREMIUM", new BigDecimal("1000.00"), "OP-CB-OK");
            assertThat(remb.partMutuelle()).isEqualByComparingTo("800.00");
            assertThat(cb.getState()).isEqualTo(CircuitBreaker.State.CLOSED);
        } finally {
            ep.stop();
        }
    }

    @Test
    void paiementsPartielsCompletsInvalides_etContenuPdf() {
        Facture facture = new Facture(
            "OP-PDF-1", "PAT-PDF-1", new BigDecimal("1000.00"),
            new BigDecimal("700.00"), new BigDecimal("300.00"), StatutFacture.EMISE);
        assertThat(facture.getStatut()).isEqualTo(StatutFacture.EMISE);

        // Paiement négatif ou nul refusé
        assertThatThrownBy(() -> facture.enregistrerPaiement(BigDecimal.ZERO))
            .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> facture.enregistrerPaiement(new BigDecimal("-5.00")))
            .isInstanceOf(IllegalArgumentException.class);

        // Paiement partiel
        facture.enregistrerPaiement(new BigDecimal("100.00"));
        assertThat(facture.getStatut()).isEqualTo(StatutFacture.PARTIELLEMENT_PAYEE);
        assertThat(facture.getMontantPaye()).isEqualByComparingTo("100.00");

        // Surpaiement refusé
        assertThatThrownBy(() -> facture.enregistrerPaiement(new BigDecimal("250.00")))
            .isInstanceOf(IllegalArgumentException.class);

        // Paiement complet
        facture.enregistrerPaiement(new BigDecimal("200.00"));
        assertThat(facture.getStatut()).isEqualTo(StatutFacture.PAYEE);
        assertThat(ModePaiement.values()).contains(ModePaiement.ESPECES, ModePaiement.CARTE_SIMULEE, ModePaiement.VIREMENT);

        // Contenu PDF OpenPDF
        FacturePdfService pdfService = new FacturePdfService();
        byte[] pdf = pdfService.genererPdf(facture);
        String raw = new String(pdf, StandardCharsets.ISO_8859_1);
        assertThat(raw).startsWith("%PDF");
        assertThat(raw.length()).isGreaterThan(500);
    }
}
