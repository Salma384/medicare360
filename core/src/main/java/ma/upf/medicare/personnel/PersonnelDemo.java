package ma.upf.medicare.personnel;

import jakarta.annotation.PostConstruct;
import jakarta.ejb.Singleton;
import jakarta.ejb.Startup;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Singleton
@Startup
public class PersonnelDemo {
    @PersistenceContext
    EntityManager em;

    @PostConstruct
    void charger() {
        for (int i = 1; i <= 10; i++) {
            String login = "medecin" + i;
            long n = em.createQuery("SELECT COUNT(m) FROM Medecin m WHERE m.login = :l", Long.class)
                    .setParameter("l", login).getSingleResult();
            if (n == 0) {
                Medecin m = new Medecin();
                m.nom = login;
                m.prenom = "Demo";
                m.login = login;
                em.persist(m);
            }
        }
    }
}
