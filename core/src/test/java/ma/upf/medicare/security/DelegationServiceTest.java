package ma.upf.medicare.security;

import jakarta.ejb.SessionContext;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@SuppressWarnings("unchecked")
class DelegationServiceTest {
    final DelegationService service = new DelegationService();
    final TypedQuery<Long> requete = mock(TypedQuery.class, RETURNS_SELF);

    @BeforeEach
    void preparer() {
        service.em = mock(EntityManager.class);
        service.ctx = mock(SessionContext.class);
        service.acces = mock(ControleAcces.class);
        when(service.ctx.getCallerPrincipal()).thenReturn(() -> "medecin1");
        when(service.em.createQuery(anyString(), eq(Long.class))).thenReturn(requete);
        when(service.acces.estTraitant(1L, "medecin1")).thenReturn(true);
        doReturn(1L).when(requete).getSingleResult();
    }

    @Test
    void leTraitantDelegue() {
        service.deleguer(1L, "medecin2", 7);
        verify(service.em).persist(any(Delegation.class));
    }

    @Test
    void unAutreMedecinNePeutPasDeleguer() {
        when(service.acces.estTraitant(1L, "medecin1")).thenReturn(false);
        assertThrows(AccesRefuseException.class, () -> service.deleguer(1L, "medecin2", 7));
    }

    @Test
    void laDureeEstLimitee() {
        assertThrows(IllegalArgumentException.class, () -> service.deleguer(1L, "medecin2", 0));
        assertThrows(IllegalArgumentException.class, () -> service.deleguer(1L, "medecin2", 31));
    }

    @Test
    void leConfrereDoitExister() {
        doReturn(0L).when(requete).getSingleResult();
        assertThrows(IllegalArgumentException.class, () -> service.deleguer(1L, "inconnu", 7));
    }
}
