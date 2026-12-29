package ma.upf.medicare.security;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.RETURNS_SELF;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import jakarta.ejb.SessionContext;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import ma.upf.medicare.audit.AuditService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@SuppressWarnings("unchecked")
class AccesInfirmierTest {
    private final ControleAcces controle = new ControleAcces();
    private final TypedQuery<Long> requete = mock(TypedQuery.class, RETURNS_SELF);

    @BeforeEach
    void preparer() {
        controle.em = mock(EntityManager.class);
        controle.ctx = mock(SessionContext.class);
        controle.audit = mock(AuditService.class);
        when(controle.em.createQuery(anyString(), eq(Long.class))).thenReturn(requete);
        when(controle.ctx.isCallerInRole("INFIRMIER")).thenReturn(true);
        when(controle.ctx.getCallerPrincipal()).thenReturn(() -> "infirmier1");
    }

    @Test
    void accedeAuPatientDeSonService() {
        doReturn(1L).when(requete).getSingleResult();

        assertDoesNotThrow(() -> controle.verifier(1L));
    }

    @Test
    void estRefuseEtTracePourUnAutreService() {
        doReturn(0L).when(requete).getSingleResult();

        assertThrows(AccesRefuseException.class, () -> controle.verifier(1L));
        verify(controle.audit).enregistrer(any());
    }
}
