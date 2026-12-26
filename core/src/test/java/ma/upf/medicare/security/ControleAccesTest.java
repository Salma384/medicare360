package ma.upf.medicare.security;

import jakarta.ejb.SessionContext;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import ma.upf.medicare.audit.AuditService;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ControleAccesTest {
    @Test
    @SuppressWarnings("unchecked")
    void unMedecinSansLienEstRefuseEtTrace() {
        var controle = new ControleAcces();
        controle.em = mock(EntityManager.class);
        controle.ctx = mock(SessionContext.class);
        controle.audit = mock(AuditService.class);
        TypedQuery<Long> requete = mock(TypedQuery.class, RETURNS_SELF);
        doReturn(0L).when(requete).getSingleResult();
        when(controle.em.createQuery(anyString(), eq(Long.class))).thenReturn(requete);
        when(controle.ctx.isCallerInRole("MEDECIN")).thenReturn(true);
        when(controle.ctx.getCallerPrincipal()).thenReturn(() -> "medecin9");

        assertThrows(AccesRefuseException.class, () -> controle.verifier(1L));
        verify(controle.audit).enregistrer(any());
    }
}
