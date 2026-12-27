package ma.upf.medicare.piece;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import ma.upf.medicare.patient.Patient;
import ma.upf.medicare.security.ControleAcces;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;

class PieceServiceTest {
    private static final byte[] PDF = {0x25, 0x50, 0x44, 0x46, 0x2D};

    @TempDir
    Path temp;
    private PieceService service;

    @BeforeEach
    void preparer() {
        System.setProperty("medicare.uploads", temp.toString());
        service = new PieceService();
        service.em = mock(EntityManager.class);
        service.acces = mock(ControleAcces.class);
    }

    @AfterEach
    void nettoyer() {
        System.clearProperty("medicare.uploads");
    }

    @Test
    void reconnaitLeTypeReel() {
        assertEquals("application/pdf", PieceService.detecterType(PDF));
        assertEquals("image/jpeg",
                PieceService.detecterType(new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF}));
        assertEquals("image/png",
                PieceService.detecterType(new byte[] {(byte) 0x89, 0x50, 0x4E, 0x47}));
        byte[] faux = {0x4D, 0x5A, 0x00, 0x00};
        byte[] court = {0x25};
        assertThrows(PieceException.class, () -> PieceService.detecterType(faux));
        assertThrows(PieceException.class, () -> PieceService.detecterType(court));
    }

    @Test
    void stockeSousUnNomAleatoire() throws IOException {
        when(service.em.find(Patient.class, 1L)).thenReturn(mock(Patient.class));

        service.ajouter(1L, "../analyse.pdf", PDF);

        ArgumentCaptor<PieceJointe> piece = ArgumentCaptor.forClass(PieceJointe.class);
        verify(service.em).persist(piece.capture());
        assertEquals(".._analyse.pdf", piece.getValue().getNomOriginal());
        assertArrayEquals(PDF, Files.readAllBytes(temp.resolve(piece.getValue().getNomStocke())));
        verify(service.acces).verifier(1L);
    }

    @Test
    void refuseTropGrosOuPatientInconnu() {
        byte[] gros = new byte[PieceService.TAILLE_MAX + 1];

        assertThrows(PieceException.class, () -> service.ajouter(1L, "a.pdf", gros));
        assertThrows(PieceException.class, () -> service.ajouter(1L, "a.pdf", PDF));
        verify(service.em, never()).persist(any());
    }

    @Test
    @SuppressWarnings("unchecked")
    void listeLesPiecesDuPatient() {
        TypedQuery<PieceJointe> requete = mock(TypedQuery.class, RETURNS_SELF);
        when(service.em.createQuery(anyString(), eq(PieceJointe.class))).thenReturn(requete);
        when(requete.getResultList()).thenReturn(List.of(new PieceJointe()));

        assertEquals(1, service.lister(1L).size());
    }

    @Test
    void refuseLaPieceDunAutrePatient() {
        PieceJointe piece = new PieceJointe();
        piece.patientId = 1L;
        when(service.em.find(PieceJointe.class, 5L)).thenReturn(piece);

        assertSame(piece, service.trouver(1L, 5L));
        assertThrows(PieceException.class, () -> service.trouver(2L, 5L));
        assertThrows(PieceException.class, () -> service.trouver(1L, 6L));
    }
}
