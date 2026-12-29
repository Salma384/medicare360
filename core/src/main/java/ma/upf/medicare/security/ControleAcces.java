package ma.upf.medicare.security;

import jakarta.annotation.Resource;
import jakarta.annotation.security.DeclareRoles;
import jakarta.ejb.EJB;
import jakarta.ejb.SessionContext;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.time.Instant;
import ma.upf.medicare.audit.AuditService;
import ma.upf.medicare.audit.JournalAudit;

@Stateless
@jakarta.annotation.security.PermitAll
@DeclareRoles({"MEDECIN", "INFIRMIER"})
public class ControleAcces {
    @PersistenceContext
    EntityManager em;
    @Resource
    SessionContext ctx;
    @EJB
    AuditService audit;

    public void verifier(Long patientId) {
        boolean medecin = ctx.isCallerInRole("MEDECIN");
        if (!medecin && !ctx.isCallerInRole("INFIRMIER")) {
            return;
        }
        String login = ctx.getCallerPrincipal().getName();
        boolean autorise = medecin
                ? estTraitant(patientId, login) || estDelegue(patientId, login)
                : estDeSonService(patientId, login);
        if (autorise) {
            return;
        }
        audit.enregistrer(new JournalAudit(login, "ACCES_REFUSE", "DossierMedical",
                String.valueOf(patientId), null));
        throw new AccesRefuseException();
    }

    public boolean estTraitant(Long patientId, String login) {
        return em.createQuery("SELECT COUNT(p) FROM Patient p "
                        + "WHERE p.id = :id AND p.medecinTraitant.login = :login", Long.class)
                .setParameter("id", patientId)
                .setParameter("login", login)
                .getSingleResult() > 0;
    }

    /** Refuse par defaut : un patient ou un infirmier sans service ne donne aucun acces. */
    private boolean estDeSonService(Long patientId, String login) {
        return em.createQuery("SELECT COUNT(p) FROM Patient p, Infirmier i "
                        + "WHERE p.id = :id AND i.login = :login AND p.service = i.service", Long.class)
                .setParameter("id", patientId)
                .setParameter("login", login)
                .getSingleResult() > 0;
    }

    private boolean estDelegue(Long patientId, String login) {
        return em.createQuery("SELECT COUNT(d) FROM Delegation d WHERE d.patientId = :id "
                        + "AND d.loginDelegue = :login AND d.expireLe > :maintenant", Long.class)
                .setParameter("id", patientId)
                .setParameter("login", login)
                .setParameter("maintenant", Instant.now())
                .getSingleResult() > 0;
    }
}
