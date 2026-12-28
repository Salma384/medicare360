package ma.upf.medicare.admin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpHeaders;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class KeycloakAdminTest {
    private static final String ID = "11111111-1111-1111-1111-111111111111";
    private static final String ISSUER = "http://kc/realms/medicare";

    private final HttpClient http = mock(HttpClient.class);
    private final List<String> appels = new ArrayList<>();
    private final KeycloakAdmin admin = new KeycloakAdmin(http, ISSUER, "secret");

    private void simuler(int statut) throws Exception {
        doAnswer(invocation -> {
            HttpRequest requete = invocation.getArgument(0);
            String chemin = requete.uri().getPath();
            appels.add(requete.method() + " " + chemin);
            String corps = "{}";
            if (chemin.endsWith("/token")) {
                corps = "{\"access_token\":\"t\"}";
            } else if (chemin.endsWith("/role-mappings/realm")) {
                corps = "[{\"name\":\"MEDECIN\"},{\"name\":\"offline_access\"}]";
            } else if (chemin.endsWith("/users") && "GET".equals(requete.method())) {
                corps = "[{\"id\":\"" + ID + "\",\"username\":\"med1\",\"enabled\":true}]";
            } else if (chemin.endsWith("/" + ID)) {
                corps = "{\"username\":\"med1\",\"enabled\":false}";
            }
            @SuppressWarnings("unchecked")
            HttpResponse<String> reponse = mock(HttpResponse.class);
            when(reponse.statusCode()).thenReturn(statut);
            when(reponse.body()).thenReturn(corps);
            when(reponse.headers()).thenReturn(HttpHeaders.of(
                    Map.of("Location", List.of("http://kc/users/" + ID)), (a, b) -> true));
            return reponse;
        }).when(http).send(any(), any());
    }

    @Test
    void listeEtTrouveLesComptes() throws Exception {
        simuler(200);

        assertEquals("MEDECIN", admin.lister("med").get(0).getRole());
        assertEquals(1, admin.lister(null).size());
        assertEquals("med1", admin.trouver(ID).getIdentifiant());
    }

    @Test
    void creeUnCompteAvecSonRole() throws Exception {
        simuler(201);

        admin.creer("inf1", "A", "B", "a@b.ma", "motdepasse-long", "INFIRMIER");

        assertEquals("POST /admin/realms/medicare/users/" + ID + "/role-mappings/realm",
                appels.get(appels.size() - 1));
    }

    @Test
    void remplaceLeRoleEtDesactive() throws Exception {
        simuler(204);

        admin.changerRole(ID, "COMPTABLE");
        admin.activer(ID, false);

        assertEquals(true, appels.contains("DELETE /admin/realms/medicare/users/" + ID + "/role-mappings/realm"));
        assertEquals("PUT /admin/realms/medicare/users/" + ID, appels.get(appels.size() - 1));
    }

    @Test
    void signaleLesErreurs() throws Exception {
        simuler(500);
        assertThrows(IllegalStateException.class, () -> admin.lister(""));

        doThrow(new IOException("coupure")).when(http).send(any(), any());
        assertThrows(IllegalStateException.class, () -> admin.lister(""));

        KeycloakAdmin sansSecret = new KeycloakAdmin(http, ISSUER, null);
        assertThrows(IllegalStateException.class, () -> sansSecret.lister(""));
    }
}
