package ma.upf.medicare.piece;

import jakarta.annotation.security.RolesAllowed;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import ma.upf.medicare.audit.Audite;
import ma.upf.medicare.patient.Patient;
import ma.upf.medicare.security.ControleAcces;

@Stateless
@RolesAllowed({"MEDECIN", "INFIRMIER"})
public class PieceService {
    static final int TAILLE_MAX = 10 * 1024 * 1024;

    @PersistenceContext
    EntityManager em;
    @EJB
    ControleAcces acces;

    /** Détermine le type réel à partir des premiers octets, sans se fier au nom. */
    static String detecterType(byte[] c) {
        if (commencePar(c, 0x25, 0x50, 0x44, 0x46)) {
            return "application/pdf";
        }
        if (commencePar(c, 0xFF, 0xD8, 0xFF)) {
            return "image/jpeg";
        }
        if (commencePar(c, 0x89, 0x50, 0x4E, 0x47)) {
            return "image/png";
        }
        throw new PieceException("Seuls les fichiers PDF, JPG et PNG sont acceptés");
    }

    private static boolean commencePar(byte[] c, int... signature) {
        if (c.length < signature.length) {
            return false;
        }
        for (int i = 0; i < signature.length; i++) {
            if ((c[i] & 0xFF) != signature[i]) {
                return false;
            }
        }
        return true;
    }

    @Audite(action = "AJOUT", entite = "PieceJointe")
    public void ajouter(Long patientId, String nom, byte[] contenu) {
        acces.verifier(patientId);
        if (contenu.length > TAILLE_MAX) {
            throw new PieceException("Fichier supérieur à 10 Mo");
        }
        if (em.find(Patient.class, patientId) == null) {
            throw new PieceException("Patient introuvable");
        }
        PieceJointe piece = new PieceJointe();
        piece.patientId = patientId;
        piece.typeMime = detecterType(contenu);
        piece.nomOriginal = nom == null ? "fichier" : nom.replaceAll("[^\\p{L}\\p{N}._ -]", "_");
        piece.nomStocke = UUID.randomUUID().toString();
        piece.taille = contenu.length;
        try {
            Files.createDirectories(dossier());
            Files.write(dossier().resolve(piece.nomStocke), contenu);
        } catch (IOException e) {
            throw new PieceException("Enregistrement du fichier impossible");
        }
        em.persist(piece);
    }

    @Audite(action = "LECTURE", entite = "PieceJointe")
    public List<PieceJointe> lister(Long patientId) {
        acces.verifier(patientId);
        return em.createQuery("SELECT p FROM PieceJointe p WHERE p.patientId = :id "
                        + "ORDER BY p.ajouteeLe DESC", PieceJointe.class)
                .setParameter("id", patientId)
                .getResultList();
    }

    @Audite(action = "TELECHARGEMENT", entite = "PieceJointe")
    public PieceJointe trouver(Long patientId, Long pieceId) {
        acces.verifier(patientId);
        PieceJointe piece = em.find(PieceJointe.class, pieceId);
        if (piece == null || !piece.patientId.equals(patientId)) {
            throw new PieceException("Pièce introuvable");
        }
        return piece;
    }

    public static Path dossier() {
        return Path.of(System.getProperty("medicare.uploads", "/opt/jboss/uploads"));
    }
}
