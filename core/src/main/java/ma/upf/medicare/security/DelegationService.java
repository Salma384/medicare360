package ma.upf.medicare.security;

import jakarta.annotation.Resource;
import jakarta.annotation.security.RolesAllowed;
import jakarta.ejb.EJB;
import jakarta.ejb.SessionContext;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.time.Duration;
import java.time.Instant;
import ma.upf.medicare.audit.Audite;

@Stateless
public class DelegationService {
    @PersistenceContext
    EntityManager em;
    @Resource
    SessionContext ctx;
    @EJB
    ControleAcces acces;

    @RolesAllowed("MEDECIN")
    @Audite(action = "DELEGATION", entite = "DossierMedical")
    public void deleguer(Long patientId, String loginConfrere, int jours) {
        if (!acces.estTraitant(patientId, ctx.getCallerPrincipal().getName())) {
            throw new AccesRefuseException();
        }
        long confreres = em.createQuery(
                        "SELECT COUNT(m) FROM Medecin m WHERE m.login = :login", Long.class)
                .setParameter("login", loginConfrere)
                .getSingleResult();
        if (jours < 1 || jours > 30 || confreres == 0) {
            throw new IllegalArgumentException("Médecin inconnu ou durée hors de 1 à 30 jours");
        }
        Delegation d = new Delegation();
        d.patientId = patientId;
        d.loginDelegue = loginConfrere;
        d.expireLe = Instant.now().plus(Duration.ofDays(jours));
        em.persist(d);
    }
}
