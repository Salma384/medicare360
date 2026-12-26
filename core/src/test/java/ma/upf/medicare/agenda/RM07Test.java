package ma.upf.medicare.agenda;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.junit.jupiter.api.Test;

class RM07Test {
    @Test
    void creneauDejaReserveRefuse() {
        ReservationService service = new ReservationService();
        service.em = mock(EntityManager.class);
        service.creneauId = 1L;
        Creneau c = new Creneau();
        c.reserve = true;
        when(service.em.find(Creneau.class, 1L, LockModeType.PESSIMISTIC_WRITE)).thenReturn(c);

        assertThrows(AgendaException.class, () -> service.confirmer(2L));
    }
}