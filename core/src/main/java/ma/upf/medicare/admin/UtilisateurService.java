package ma.upf.medicare.admin;

import jakarta.annotation.security.RolesAllowed;
import jakarta.ejb.Stateless;
import jakarta.inject.Inject;
import java.util.List;
import ma.upf.medicare.audit.Audite;
import ma.upf.medicare.web.model.NavigationMenuBuilder;

@Stateless
@RolesAllowed("ADMIN")
public class UtilisateurService {
    @Inject
    KeycloakAdmin keycloak;

    public List<Utilisateur> lister(String recherche) {
        return keycloak.lister(recherche);
    }

    @Audite(action = "CREATION", entite = "Utilisateur")
    public void creer(String identifiant, String prenom, String nom, String email,
            String motDePasse, String role) {
        if (motDePasse == null || motDePasse.length() < 12) {
            throw new IllegalArgumentException("Mot de passe : 12 caracteres minimum");
        }
        keycloak.creer(obligatoire(identifiant), obligatoire(prenom), obligatoire(nom),
                obligatoire(email), motDePasse, roleValide(role));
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
