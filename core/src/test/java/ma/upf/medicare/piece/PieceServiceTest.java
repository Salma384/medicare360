package ma.upf.medicare.piece;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class PieceServiceTest {
    @Test
    void reconnaitLeTypeReel() {
        byte[] pdf = {0x25, 0x50, 0x44, 0x46, 0x2D};
        byte[] faux = {0x4D, 0x5A, 0x00, 0x00};

        assertEquals("application/pdf", PieceService.detecterType(pdf));
        assertThrows(PieceException.class, () -> PieceService.detecterType(faux));
    }
}
