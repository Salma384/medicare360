package ma.upf.medicare.audit;

import jakarta.enterprise.inject.Instance;
import jakarta.interceptor.InvocationContext;
import jakarta.security.enterprise.SecurityContext;
import jakarta.servlet.http.HttpServletRequest;
import java.security.Principal;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class RM08Test {
    @Audite(action = "LECTURE", entite = "DossierMedical")
    public void lire(Long id) { }

    @Test
    @SuppressWarnings("unchecked")
    void uneLectureDeDossierEstTracee() throws Exception {
        var intercepteur = new AuditInterceptor();
        intercepteur.service = mock(AuditService.class);
        intercepteur.securite = mock(SecurityContext.class);
        intercepteur.requete = mock(Instance.class);

        Principal medecin = () -> "medecin1";
        when(intercepteur.securite.getCallerPrincipal()).thenReturn(medecin);
        var http = mock(HttpServletRequest.class);
        when(http.getRemoteAddr()).thenReturn("10.0.0.5");
        when(intercepteur.requete.get()).thenReturn(http);
        var ctx = mock(InvocationContext.class);
        when(ctx.getMethod()).thenReturn(RM08Test.class.getMethod("lire", Long.class));
        when(ctx.getParameters()).thenReturn(new Object[] {42L});

        intercepteur.tracer(ctx);

        var ligne = ArgumentCaptor.forClass(JournalAudit.class);
        verify(intercepteur.service).enregistrer(ligne.capture());
        assertEquals("medecin1", ligne.getValue().getUtilisateur());
        assertEquals("LECTURE", ligne.getValue().getAction());
        assertEquals("42", ligne.getValue().getEntiteId());
        assertEquals("10.0.0.5", ligne.getValue().getAdresseIp());
        verify(ctx).proceed();
    }
}
