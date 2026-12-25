package ma.upf.medicare.audit;

import jakarta.annotation.Priority;
import jakarta.enterprise.context.ContextNotActiveException;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import jakarta.interceptor.AroundInvoke;
import jakarta.interceptor.Interceptor;
import jakarta.interceptor.InvocationContext;
import jakarta.security.enterprise.SecurityContext;
import jakarta.servlet.http.HttpServletRequest;

@Audite
@Interceptor
@Priority(Interceptor.Priority.APPLICATION)
public class AuditInterceptor {
    @Inject AuditService service;
    @Inject SecurityContext securite;
    @Inject Instance<HttpServletRequest> requete;

    @AroundInvoke
    public Object tracer(InvocationContext ctx) throws Exception {
        Audite audite = ctx.getMethod().getAnnotation(Audite.class);
        if (audite == null) {
            audite = ctx.getMethod().getDeclaringClass().getAnnotation(Audite.class);
        }
        var principal = securite.getCallerPrincipal();
        var parametres = ctx.getParameters();
        service.enregistrer(new JournalAudit(
                principal == null ? "systeme" : principal.getName(),
                audite.action().isEmpty() ? ctx.getMethod().getName() : audite.action(),
                audite.entite(),
                parametres.length == 0 ? null : String.valueOf(parametres[0]),
                adresseIp()));
        return ctx.proceed();
    }

    private String adresseIp() {
        try {
            return requete.get().getRemoteAddr();
        } catch (ContextNotActiveException | IllegalStateException e) {
            return null;
        }
    }
}
