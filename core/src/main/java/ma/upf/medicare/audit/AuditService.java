package ma.upf.medicare.audit;

import jakarta.ejb.Stateless;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;

@Stateless
public class AuditService {
    @PersistenceContext(unitName = "medicarePU")
    EntityManager em;

    @TransactionAttribute(TransactionAttributeType.REQUIRES_NEW)
    public void enregistrer(JournalAudit ligne) {
        em.persist(ligne);
    }

    public List<JournalAudit> lister(int page, int taille) {
        return requete().setFirstResult(page * taille).setMaxResults(taille).getResultList();
    }

    public List<JournalAudit> tout() {
        return requete().getResultList();
    }

    private jakarta.persistence.TypedQuery<JournalAudit> requete() {
        return em.createQuery("SELECT j FROM JournalAudit j ORDER BY j.id DESC", JournalAudit.class);
    }
}
