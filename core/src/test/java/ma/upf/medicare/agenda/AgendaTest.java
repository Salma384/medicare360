package ma.upf.medicare.agenda;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalTime;
import org.junit.jupiter.api.Test;

class AgendaTest {
    @Test
    void decoupeEtRefuseLesMauvaisesDurees() {
        LocalTime neuf = LocalTime.of(9, 0);
        LocalTime dix = LocalTime.of(10, 0);

        assertEquals(3, AgendaService.decouper(neuf, dix, 20).size());
        assertThrows(AgendaException.class, () -> AgendaService.decouper(neuf, dix, 25));
    }
}