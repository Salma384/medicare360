package ma.upf.medicare.admin;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class UtilisateurServiceTest {
    private final UtilisateurService service = new UtilisateurService();

    @BeforeEach
    void preparer() {
        service.keycloak = mock(KeycloakAdmin.class);
        when(service.keycloak.trouver("id")).thenReturn(new Utilisateur("id", "med1", "MEDECIN", true));
    }

    @Test
    void transmetLesOperationsValides() {
        service.lister("a");
        service.creer("inf1", "A", "B", "a@b.ma", "motdepasse-long", "COMPTABLE", null);
        service.changerRole("id", "COMPTABLE", "admin1");
        service.activer("id", false, "admin1");

        verify(service.keycloak).creer("inf1", "A", "B", "a@b.ma", "motdepasse-long", "COMPTABLE");
        verify(service.keycloak).changerRole("id", "COMPTABLE");
        verify(service.keycloak).activer("id", false);
    }

    @Test
    void refuseLesDemandesInvalides() {
        assertThrows(IllegalArgumentException.class,
                () -> service.creer("u", "A", "B", "a@b.ma", "court", "ADMIN", null));
        assertThrows(IllegalArgumentException.class,
                () -> service.creer(" ", "A", "B", "a@b.ma", "motdepasse-long", "ADMIN", null));
        assertThrows(IllegalArgumentException.class,
                () -> service.changerRole("id", "SERVICE", "admin1"));
        assertThrows(IllegalArgumentException.class, () -> service.activer("id", false, "med1"));
    }
}
