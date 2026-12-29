package ma.upf.medicare.web.model;

import jakarta.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Builds the role-aware navigation menu from the authenticated user's Keycloak roles.
 * Never invents fake business data; unimplemented modules are explicitly marked as unavailable.
 */
public final class NavigationMenuBuilder {

    public static final List<String> ALL_ROLES = List.of(
            "ADMIN",
            "MEDECIN",
            "INFIRMIER",
            "PHARMACIEN",
            "LABORANTIN",
            "COMPTABLE",
            "PATIENT"
    );

    private static final Map<String, List<MenuItem>> ROLE_MENUS = Map.of(
            "ADMIN", List.of(
                    new MenuItem("dashboard", "nav.dashboard", "nav.dashboard.desc", "/dashboard", "activity", true),
                    new MenuItem("admin-users", "nav.admin.users", "nav.admin.users.desc", "/admin/utilisateurs", "users", true),
                    new MenuItem("admin-audit", "nav.admin.audit", "nav.admin.audit.desc", null, "shield", false),
                    new MenuItem("admin-health", "nav.admin.health", "nav.admin.health.desc", "/health", "activity", true)
            ),
            "MEDECIN", List.of(
                    new MenuItem("dashboard", "nav.dashboard", "nav.dashboard.desc", "/dashboard", "activity", true),
                    new MenuItem("med-patients", "nav.medecin.patients", "nav.medecin.patients.desc", "/patients", "folder", true),
                    new MenuItem("med-consultations", "nav.medecin.consultations", "nav.medecin.consultations.desc", null, "stethoscope", false),
                    new MenuItem("med-planning", "nav.medecin.planning", "nav.medecin.planning.desc", "/rendezvous", "calendar", true)
            ),
            "INFIRMIER", List.of(
                    new MenuItem("inf-soins", "nav.infirmier.soins", "nav.infirmier.soins.desc", null, "heart", false),
                    new MenuItem("inf-gardes", "nav.infirmier.gardes", "nav.infirmier.gardes.desc", null, "calendar", false)
            ),
            "PHARMACIEN", List.of(
                    new MenuItem("dashboard", "nav.dashboard", "nav.dashboard.desc", "/dashboard", "activity", true),
                    new MenuItem("phar-stock", "nav.pharmacien.stock", "nav.pharmacien.stock.desc", null, "pill", false),
                    new MenuItem("phar-ordonnances", "nav.pharmacien.ordonnances", "nav.pharmacien.ordonnances.desc", null, "clipboard", false)
            ),
            "LABORANTIN", List.of(
                    new MenuItem("lab-demandes", "nav.laborantin.demandes", "nav.laborantin.demandes.desc", null, "flask", false),
                    new MenuItem("lab-resultats", "nav.laborantin.resultats", "nav.laborantin.resultats.desc", null, "file", false)
            ),
            "COMPTABLE", List.of(
                    new MenuItem("dashboard", "nav.dashboard", "nav.dashboard.desc", "/dashboard", "activity", true),
                    new MenuItem("comp-factures", "nav.comptable.factures", "nav.comptable.factures.desc", null, "receipt", false),
                    new MenuItem("comp-mutuelles", "nav.comptable.mutuelles", "nav.comptable.mutuelles.desc", null, "building", false)
            ),
            "PATIENT", List.of(
                    new MenuItem("waiting", "nav.waiting", "nav.waiting.desc", "/teleconsultation/attente", "calendar", true),
                    new MenuItem("pat-dossier", "nav.patient.dossier", "nav.patient.dossier.desc", null, "folder", false),
                    new MenuItem("pat-rdv", "nav.patient.rdv", "nav.patient.rdv.desc", "/rendezvous", "calendar", true),
                    new MenuItem("pat-factures", "nav.patient.factures", "nav.patient.factures.desc", null, "receipt", false)
            )
    );

    private NavigationMenuBuilder() {
    }

    /**
     * Resolves the Keycloak roles held by the current request's user.
     */
    public static List<String> resolveUserRoles(HttpServletRequest req) {
        List<String> roles = new ArrayList<>();
        for (String role : ALL_ROLES) {
            if (req.isUserInRole(role)) {
                roles.add(role);
            }
        }
        return List.copyOf(roles);
    }

    /**
     * Builds an ordered, deduplicated list of menu items for the given roles.
     */
    public static List<MenuItem> buildMenu(List<String> roles) {
        Map<String, MenuItem> items = new LinkedHashMap<>();
        items.put("home", new MenuItem("home", "nav.home", "nav.home.desc", "/home", "home", true));

        if (roles != null) {
            for (String role : roles) {
                List<MenuItem> roleItems = ROLE_MENUS.get(role);
                if (roleItems != null) {
                    for (MenuItem item : roleItems) {
                        items.putIfAbsent(item.id(), item);
                    }
                }
            }
        }

        items.put("profil", new MenuItem("profil", "nav.profil", "nav.profil.desc", "/profil", "user", true));
        return List.copyOf(items.values());
    }
}
