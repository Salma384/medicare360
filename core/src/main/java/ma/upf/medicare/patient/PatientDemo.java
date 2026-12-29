package ma.upf.medicare.patient;

import jakarta.annotation.PostConstruct;
import jakarta.ejb.DependsOn;
import jakarta.ejb.Singleton;
import jakarta.ejb.Startup;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import ma.upf.medicare.personnel.Medecin;

@Singleton
@Startup
@DependsOn("PersonnelDemo")
public class PatientDemo {
    @PersistenceContext
    EntityManager em;

    @PostConstruct
    void charger() {
        for (int i = 1; i <= 200; i++) {
            String cin = i == 1 ? "DEMO-A" : i == 2 ? "DEMO-B" : "DEMO-" + i;
            creer(cin, "medecin" + ((i - 1) % 10 + 1), i % 2 == 0 ? "Cardiologie" : "Urgences");
        }
    }

    private void creer(String cin, String login, String service) {
        long n = em.createNamedQuery("Patient.compterParCin", Long.class)
                .setParameter("cin", cin).getSingleResult();
        if (n == 0) {
            Patient p = new Patient();
            p.cin = cin;
            p.nom = cin;
            p.prenom = "Demo";
            p.service = service;
            p.medecinTraitant = em.createQuery(
                            "SELECT m FROM Medecin m WHERE m.login = :l", Medecin.class)
                    .setParameter("l", login).getSingleResult();
            if ("DEMO-A".equals(cin)) {
                p.login = "patient1";
            }
            em.persist(p);
            return;
        }
        em.createQuery("UPDATE Patient p SET p.service = :s WHERE p.cin = :c AND p.service IS NULL")
                .setParameter("s", service).setParameter("c", cin).executeUpdate();
        if ("DEMO-A".equals(cin)) {
            // Base déjà remplie : relie le compte Keycloak de démonstration à sa fiche
            em.createQuery("UPDATE Patient p SET p.login = 'patient1' "
                    + "WHERE p.cin = 'DEMO-A' AND p.login IS NULL").executeUpdate();
        }
    }
}
