package ma.upf.medicare.security;

import jakarta.ejb.SessionContext;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import ma.upf.medicare.audit.AuditService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@SuppressWarnings("unchecked")
class ControleAccesTest {
    final ControleAcces controle = new ControleAcces();
    final TypedQuery<Long> requete = mock(TypedQuery.class, RETURNS_SELF);

    @BeforeEach
    void preparer() {
        controle.em = mock(EntityManager.class);
        controle.ctx = mock(SessionContext.class);
        controle.audit = mock(AuditService.class);
        when(controle.em.createQuery(anyString(), eq(Long.class))).thenReturn(requete);
        when(controle.ctx.isCallerInRole("MEDECIN")).thenReturn(true);
        when(controle.ctx.getCallerPrincipal()).thenReturn(() -> "medecin9");
    }

    @Test
    void unInfirmierNEstPasConcerne() {
        when(controle.ctx.isCallerInRole("MEDECIN")).thenReturn(false);
        assertDoesNotThrow(() -> controle.verifier(1L));
    }

    @Test
    void leTraitantAccede() {
        doReturn(1L).when(requete).getSingleResult();
        assertDoesNotThrow(() -> controle.verifier(1L));
    }

    @Test
    void leDelegueAccede() {
        doReturn(0L).doReturn(1L).when(requete).getSingleResult();
        assertDoesNotThrow(() -> controle.verifier(1L));
    }

    @Test
    void unMedecinSansLienEstRefuseEtTrace() {
        doReturn(0L).when(requete).getSingleResult();
        assertThrows(AccesRefuseException.class, () -> controle.verifier(1L));
        verify(controle.audit).enregistrer(any());
    }
}
