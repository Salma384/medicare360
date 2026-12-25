package ma.upf.medicare.audit;

import jakarta.annotation.security.PermitAll;
import jakarta.annotation.security.RolesAllowed;
import jakarta.ejb.Stateless;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import java.util.List;

@Stateless
public class AuditService {
    @PersistenceContext(unitName = "medicarePU")
    EntityManager em;

    // Ouvert à tous : chaque accès doit être tracé, quel que soit l'appelant
    @PermitAll
    @TransactionAttribute(TransactionAttributeType.REQUIRES_NEW)
    public void enregistrer(JournalAudit ligne) {
        em.persist(ligne);
    }

    @RolesAllowed("ADMIN")
    public List<JournalAudit> lister(int page, int taille) {
        return requete().setFirstResult(page * taille).setMaxResults(taille).getResultList();
    }

    @RolesAllowed("ADMIN")
    public List<JournalAudit> tout() {
        return requete().getResultList();
    }

    private TypedQuery<JournalAudit> requete() {
        return em.createQuery("SELECT j FROM JournalAudit j ORDER BY j.id DESC", JournalAudit.class);
    }
}
