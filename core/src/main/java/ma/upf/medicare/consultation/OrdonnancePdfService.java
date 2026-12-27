package ma.upf.medicare.consultation;

import jakarta.annotation.security.RolesAllowed;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import ma.upf.medicare.audit.Audite;
import ma.upf.medicare.security.ControleAcces;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;

@Stateless
@RolesAllowed("MEDECIN")
public class OrdonnancePdfService {
    private static final int LIGNES_PAR_PAGE = 40;

    @PersistenceContext
    EntityManager em;
    @EJB
    ControleAcces acces;

    @Audite(action = "IMPRESSION", entite = "Ordonnance")
    public byte[] generer(Long ordonnanceId) {
        Ordonnance o = em.find(Ordonnance.class, ordonnanceId);
        if (o == null) {
            throw new ConsultationException("Ordonnance introuvable");
        }
        var patient = o.consultation.patient;
        acces.verifier(patient.getId());
        List<String> lignes = new ArrayList<>();
        lignes.add("MediCare 360 - Ordonnance n° " + ordonnanceId);
        lignes.add("Date : " + o.consultation.date.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
        lignes.add("Patient n° " + patient.getId());
        lignes.add("Médecin : " + o.consultation.loginMedecin);
        lignes.add(" ");
        for (LigneOrdonnance l : o.lignes) {
            lignes.add("- " + l.medicament + " : " + l.posologie + ", " + l.dureeJours + " jour(s)");
        }
        return ecrire(lignes);
    }

    static byte[] ecrire(List<String> lignes) {
        try (PDDocument document = new PDDocument();
                ByteArrayOutputStream sortie = new ByteArrayOutputStream()) {
            var police = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
            for (int debut = 0; debut < lignes.size(); debut += LIGNES_PAR_PAGE) {
                PDPage page = new PDPage();
                document.addPage(page);
                try (PDPageContentStream flux = new PDPageContentStream(document, page)) {
                    flux.beginText();
                    flux.setFont(police, 12);
                    flux.setLeading(16);
                    flux.newLineAtOffset(50, 730);
                    int fin = Math.min(debut + LIGNES_PAR_PAGE, lignes.size());
                    for (String ligne : lignes.subList(debut, fin)) {
                        // La police standard ne sait écrire que les caractères latins
                        flux.showText(ligne.replaceAll("[^\\x20-\\x7E\\u00A0-\\u00FF]", "?"));
                        flux.newLine();
                    }
                    flux.endText();
                }
            }
            document.save(sortie);
            return sortie.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
