package ma.upf.medicare.admin;

import jakarta.annotation.PostConstruct;
import jakarta.ejb.Singleton;
import jakarta.ejb.Startup;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Singleton
@Startup
public class CliniqueDemo {
    @PersistenceContext
    EntityManager em;

    @PostConstruct
    void charger() {
        long n = em.createQuery("SELECT COUNT(c) FROM Clinique c", Long.class).getSingleResult();
        if (n > 0) {
            return;
        }
        for (String ville : new String[] {"Fès", "Meknès", "Rabat"}) {
            Clinique c = new Clinique();
            c.nom = "Clinique " + ville;
            c.ville = ville;
            em.persist(c);
            for (String nom : new String[] {"Cardiologie", "Pédiatrie"}) {
                ServiceMedical s = new ServiceMedical();
                s.nom = nom;
                s.clinique = c;
                em.persist(s);
            }
        }
    }
}
