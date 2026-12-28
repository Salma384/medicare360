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
            String specialite = "medecin1".equals(login) ? "Médecine générale" : "Cardiologie";
            if (n == 0) {
                Medecin m = new Medecin();
                m.nom = login;
                m.prenom = "Demo";
                m.login = login;
                m.specialite = specialite;
                em.persist(m);
            } else {
                em.createQuery("UPDATE Medecin m SET m.specialite = :s "
                                + "WHERE m.login = :l AND m.specialite IS NULL")
                        .setParameter("s", specialite).setParameter("l", login).executeUpdate();
            }
        }
    }
}
