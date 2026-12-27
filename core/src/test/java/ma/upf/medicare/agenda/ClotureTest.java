package ma.upf.medicare.agenda;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import jakarta.ejb.SessionContext;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.TypedQuery;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

class ClotureTest {
    private final EntityManager em = mock(EntityManager.class);

    private RendezVous rdv(LocalDateTime debut) {
        RendezVous r = new RendezVous();
        r.creneau = new Creneau();
        r.creneau.debut = debut;
        return r;
    }

    @Test
    void constatePresenceOuAbsenceApresLeRendezVous() {
        ListeAttenteService service = new ListeAttenteService();
        service.em = em;
        service.ctx = mock(SessionContext.class);
        RendezVous passe = rdv(LocalDateTime.now().minusHours(1));
        RendezVous present = rdv(LocalDateTime.now().minusHours(1));
        RendezVous futur = rdv(LocalDateTime.now().plusDays(1));
        when(em.find(RendezVous.class, 1L, LockModeType.PESSIMISTIC_WRITE)).thenReturn(passe);
        when(em.find(RendezVous.class, 2L, LockModeType.PESSIMISTIC_WRITE)).thenReturn(present);
        when(em.find(RendezVous.class, 3L, LockModeType.PESSIMISTIC_WRITE)).thenReturn(futur);

        service.cloturer(1L, false);
        service.cloturer(2L, true);

        assertEquals(StatutRendezVous.ABSENT, passe.statut);
        assertEquals(StatutRendezVous.HONORE, present.statut);
        assertThrows(AgendaException.class, () -> service.cloturer(3L, true));
    }

    @Test
    @SuppressWarnings("unchecked")
    void listeLesRendezVousAClore() {
        PortailRendezVous portail = new PortailRendezVous();
        portail.em = em;
        portail.ctx = mock(SessionContext.class);
        TypedQuery<RendezVous> requete = mock(TypedQuery.class, RETURNS_SELF);
        when(requete.getResultList())
                .thenReturn(List.of(rdv(LocalDateTime.of(2026, 12, 1, 9, 0))));
        when(em.createQuery(anyString(), eq(RendezVous.class))).thenReturn(requete);

        assertEquals("01/12/2026 09:00", portail.aCloturer(1L).get(0).getLibelle());
    }
}
