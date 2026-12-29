package ma.upf.medicare.admin;

import jakarta.annotation.security.RolesAllowed;
import jakarta.ejb.Stateless;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;
import java.util.Locale;
import ma.upf.medicare.audit.Audite;
import ma.upf.medicare.personnel.Fiches;
import ma.upf.medicare.web.model.NavigationMenuBuilder;

@Stateless
@RolesAllowed("ADMIN")
public class UtilisateurService {
    @Inject
    KeycloakAdmin keycloak;
    @PersistenceContext
    EntityManager em;

    public List<Utilisateur> lister(String recherche) {
        return keycloak.lister(recherche);
    }

    @Audite(action = "CREATION", entite = "Utilisateur")
    public void creer(String identifiant, String prenom, String nom, String email,
            String motDePasse, String role, String affectation) {
        if (motDePasse == null || motDePasse.length() < 12) {
            throw new IllegalArgumentException("Mot de passe : 12 caracteres minimum");
        }
        // Keycloak enregistre les identifiants en minuscules : la fiche doit correspondre.
        String login = obligatoire(identifiant).toLowerCase(Locale.ROOT);
        String prenomNet = obligatoire(prenom);
        String nomNet = obligatoire(nom);
        String emailNet = obligatoire(email);
        if (Fiches.requise(roleValide(role))) {
            // Enregistree avant l'appel : un echec de Keycloak annule la transaction.
            creerFiche(role, login, prenomNet, nomNet, obligatoire(affectation));
        }
        keycloak.creer(login, prenomNet, nomNet, emailNet, motDePasse, role);
    }

    private void creerFiche(String role, String login, String prenom, String nom, String affectation) {
        long existantes = em.createQuery("SELECT COUNT(p) FROM Personnel p WHERE p.login = :l", Long.class)
                .setParameter("l", login).getSingleResult();
        if (existantes > 0) {
            throw new IllegalArgumentException("Identifiant deja utilise par une fiche");
        }
        em.persist(Fiches.creer(role, login, prenom, nom, affectation));
        em.flush();
    }

    @Audite(action = "MODIFICATION_ROLE", entite = "Utilisateur")
    public void changerRole(String id, String role, String auteur) {
        refuserSonPropreCompte(id, auteur);
        keycloak.changerRole(id, roleValide(role));
    }

    @Audite(action = "ACTIVATION", entite = "Utilisateur")
    public void activer(String id, boolean actif, String auteur) {
        refuserSonPropreCompte(id, auteur);
        keycloak.activer(id, actif);
    }

    private void refuserSonPropreCompte(String id, String auteur) {
        if (keycloak.trouver(id).getIdentifiant().equalsIgnoreCase(auteur)) {
            throw new IllegalArgumentException("Vous ne pouvez pas modifier votre propre compte");
        }
    }

    private static String roleValide(String role) {
        if (role == null || !NavigationMenuBuilder.ALL_ROLES.contains(role)) {
            throw new IllegalArgumentException("Role inconnu");
        }
        return role;
    }

    private static String obligatoire(String valeur) {
        if (valeur == null || valeur.isBlank()) {
            throw new IllegalArgumentException("Valeur obligatoire");
        }
        return valeur.trim();
    }
}
