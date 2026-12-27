package ma.upf.medicare.admin;

import jakarta.annotation.security.RolesAllowed;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;
import ma.upf.medicare.audit.Audite;

@Stateless
@RolesAllowed("ADMIN")
public class AdministrationService {
    @PersistenceContext
    EntityManager em;

    public List<Clinique> cliniques() {
        return em.createQuery("SELECT c FROM Clinique c ORDER BY c.nom", Clinique.class)
                .getResultList();
    }

    public List<ServiceMedical> services() {
        return em.createQuery("SELECT s FROM ServiceMedical s JOIN FETCH s.clinique "
                + "ORDER BY s.clinique.nom, s.nom", ServiceMedical.class).getResultList();
    }

    @Audite(action = "CREATION", entite = "Clinique")
    public void ajouterClinique(String nom, String ville) {
        Clinique c = new Clinique();
        c.nom = obligatoire(nom);
        c.ville = obligatoire(ville);
        em.persist(c);
    }

    @Audite(action = "CREATION", entite = "Service")
    public void ajouterService(Long cliniqueId, String nom) {
        Clinique c = em.find(Clinique.class, cliniqueId);
        if (c == null) {
            throw new IllegalArgumentException("Clinique introuvable");
        }
        ServiceMedical s = new ServiceMedical();
        s.nom = obligatoire(nom);
        s.clinique = c;
        em.persist(s);
    }

    private static String obligatoire(String valeur) {
        if (valeur == null || valeur.isBlank()) {
            throw new IllegalArgumentException("Valeur obligatoire");
        }
        return valeur.trim();
    }
}
