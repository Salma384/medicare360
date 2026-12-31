package ma.upf.medicare.billing.service;

import ma.upf.medicare.billing.entity.Facture;
import ma.upf.medicare.billing.enums.StatutFacture;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class FacturePdfServiceTest {

    @Test
    void genererPdf_produitUnPdfValide() {
        FacturePdfService pdfService = new FacturePdfService();
        Facture f = new Facture("OP-PDF-1", "PAT-1", new BigDecimal("250.00"),
            new BigDecimal("175.00"), new BigDecimal("75.00"), StatutFacture.EMISE);

        byte[] pdf = pdfService.genererPdf(f);

        assertNotNull(pdf);
        assertTrue(pdf.length > 100);
        assertEquals("%PDF", new String(pdf, 0, 4));
    }
}
