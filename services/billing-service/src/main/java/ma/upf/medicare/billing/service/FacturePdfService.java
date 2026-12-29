package ma.upf.medicare.billing.service;

import com.lowagie.text.Document;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfWriter;
import ma.upf.medicare.billing.entity.Facture;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;

@Service
public class FacturePdfService {

    public byte[] genererPdf(Facture facture) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = new Document();
            PdfWriter.getInstance(document, out);
            document.open();
            document.add(new Paragraph("MediCare360 - Facture #" + facture.getId()));
            document.add(new Paragraph("Référence opération : " + facture.getReferenceOperation()));
            document.add(new Paragraph("Patient : " + facture.getReferencePatient()));
            document.add(new Paragraph("Montant total : " + facture.getMontantTotal() + " MAD"));
            document.add(new Paragraph("Part mutuelle : " + facture.getPartMutuelle() + " MAD"));
            document.add(new Paragraph("Part patient : " + facture.getPartPatient() + " MAD"));
            document.add(new Paragraph("Montant payé : " + facture.getMontantPaye() + " MAD"));
            document.add(new Paragraph("Statut : " + facture.getStatut()));
            document.close();
            return out.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("Erreur lors de la génération PDF", e);
        }
    }
}
