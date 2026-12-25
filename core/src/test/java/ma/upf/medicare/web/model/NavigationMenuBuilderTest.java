package ma.upf.medicare.web.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.junit.jupiter.api.Test;

class NavigationMenuBuilderTest {

    @Test
    void resolvesOnlyAssignedKeycloakRoles() {
        HttpServletRequest req = mock(HttpServletRequest.class);
        when(req.isUserInRole("MEDECIN")).thenReturn(true);
        when(req.isUserInRole("ADMIN")).thenReturn(false);

        List<String> roles = NavigationMenuBuilder.resolveUserRoles(req);

        assertEquals(List.of("MEDECIN"), roles);
    }

    @Test
    void buildsAdminMenuWithAvailableHealthEndpoint() {
        List<MenuItem> items = NavigationMenuBuilder.buildMenu(List.of("ADMIN"));

        assertTrue(items.stream().anyMatch(i -> "home".equals(i.id()) && i.available()));
        assertTrue(items.stream().anyMatch(i -> "admin-health".equals(i.id()) && i.available()));
        assertTrue(items.stream().anyMatch(i -> "admin-users".equals(i.id()) && !i.available()));
        assertTrue(items.stream().anyMatch(i -> "profil".equals(i.id()) && i.available()));
        assertFalse(items.stream().anyMatch(i -> i.id().startsWith("med-")));
    }

    @Test
    void buildsPatientMenuWithoutStaffModules() {
        List<MenuItem> items = NavigationMenuBuilder.buildMenu(List.of("PATIENT"));

        assertTrue(items.stream().anyMatch(i -> "pat-dossier".equals(i.id()) && !i.available()));
        assertFalse(items.stream().anyMatch(i -> i.id().startsWith("admin-")));
        assertFalse(items.stream().anyMatch(i -> i.id().startsWith("phar-")));
    }

    @Test
    void deduplicatesItemsWhenUserHasMultipleRoles() {
        List<MenuItem> items = NavigationMenuBuilder.buildMenu(List.of("MEDECIN", "MEDECIN"));
        long count = items.stream().filter(i -> "med-patients".equals(i.id())).count();
        assertEquals(1, count);
    }

    @Test
    void buildsDistinctRoleSpecificMenusForAllSevenRoles() {
        assertEquals(7, NavigationMenuBuilder.ALL_ROLES.size());
        for (String role : NavigationMenuBuilder.ALL_ROLES) {
            List<MenuItem> items = NavigationMenuBuilder.buildMenu(List.of(role));
            assertTrue(items.size() >= 4, "Role " + role + " should have home, profil, and role-specific items");
            assertEquals("home", items.get(0).id());
            assertEquals("profil", items.get(items.size() - 1).id());
        }
    }
}
