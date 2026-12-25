package ma.upf.medicare.agenda;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

class RM06Test {
    @Test
    void respecteLesLimites() {
        assertDoesNotThrow(() -> RegleRM06.verifierLimites(24, 2));
        assertThrows(AgendaException.class, () -> RegleRM06.verifierLimites(25, 0));
        assertThrows(AgendaException.class, () -> RegleRM06.verifierLimites(0, 3));
    }

    @Test
    void bloqueApresTroisAbsences() {
        LocalDateTime now = LocalDateTime.now();
        var deux = List.of(now.minusDays(5), now.minusDays(10));
        var trois = List.of(now.minusDays(5), now.minusDays(10), now.minusDays(20));

        assertFalse(RegleRM06.bloqueEnLigne(deux, now));
        assertTrue(RegleRM06.bloqueEnLigne(trois, now));
    }
}