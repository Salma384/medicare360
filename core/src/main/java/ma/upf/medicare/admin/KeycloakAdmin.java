package ma.upf.medicare.admin;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.json.Json;
import jakarta.json.JsonArray;
import jakarta.json.JsonObject;
import jakarta.json.JsonStructure;
import jakarta.json.JsonValue;
import java.io.IOException;
import java.io.StringReader;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import ma.upf.medicare.web.model.NavigationMenuBuilder;

/** Appels a l'API d'administration de Keycloak (compte de service medicare-admin). */
@ApplicationScoped
public class KeycloakAdmin {
    private static final Duration DELAI = Duration.ofSeconds(5);
    private static final String GET = "GET";
    private static final String POST = "POST";
    private static final String JSON = "application/json";
    private static final String USERS = "/users/";
    private static final String ROLES_DU_COMPTE = "/role-mappings/realm";

    private final HttpClient http;
    private final String issuer;
    private final String secret;

    public KeycloakAdmin() {
        this(HttpClient.newBuilder().connectTimeout(DELAI).build(),
                System.getenv("OIDC_ISSUER"), System.getenv("KEYCLOAK_ADMIN_CLIENT_SECRET"));
    }

    KeycloakAdmin(HttpClient http, String issuer, String secret) {
        this.http = http;
        this.issuer = issuer;
        this.secret = secret;
    }

    public List<Utilisateur> lister(String recherche) {
        String filtre = recherche == null ? "" : URLEncoder.encode(recherche.trim(), StandardCharsets.UTF_8);
        String jeton = jeton();
        List<Utilisateur> resultat = new ArrayList<>();
        for (JsonObject u : tableau(appel(jeton, GET, "/users?max=50&search=" + filtre, null))
                .getValuesAs(JsonObject.class)) {
            String id = u.getString("id");
            resultat.add(new Utilisateur(id, u.getString("username"), roleMetier(jeton, id),
                    u.getBoolean("enabled")));
        }
        return resultat;
    }

    public Utilisateur trouver(String id) {
        String jeton = jeton();
        JsonObject u = objet(appel(jeton, GET, USERS + uuid(id), null));
        return new Utilisateur(id, u.getString("username"), roleMetier(jeton, id), u.getBoolean("enabled"));
    }

    public void creer(String identifiant, String prenom, String nom, String email,
            String motDePasse, String role) {
        String jeton = jeton();
        JsonObject compte = Json.createObjectBuilder()
                .add("username", identifiant)
                .add("firstName", prenom)
                .add("lastName", nom)
                .add("email", email)
                .add("enabled", true)
                .add("credentials", Json.createArrayBuilder().add(Json.createObjectBuilder()
                        .add("type", "password")
                        .add("value", motDePasse)
                        .add("temporary", true)))
                .build();
        String emplacement = appel(jeton, POST, "/users", compte.toString())
                .headers().firstValue("Location")
                .orElseThrow(() -> new IllegalStateException("Reponse Keycloak incomplete"));
        attribuer(jeton, emplacement.substring(emplacement.lastIndexOf('/') + 1), role);
    }

    public void changerRole(String id, String role) {
        String jeton = jeton();
        String chemin = USERS + uuid(id) + ROLES_DU_COMPTE;
        var retrait = Json.createArrayBuilder();
        for (JsonObject r : tableau(appel(jeton, GET, chemin, null)).getValuesAs(JsonObject.class)) {
            String nom = r.getString("name");
            if (!nom.equals(role) && NavigationMenuBuilder.ALL_ROLES.contains(nom)) {
                retrait.add(r);
            }
        }
        JsonArray aRetirer = retrait.build();
        attribuer(jeton, id, role);
        if (!aRetirer.isEmpty()) {
            appel(jeton, "DELETE", chemin, aRetirer.toString());
        }
    }

    public void activer(String id, boolean actif) {
        String corps = Json.createObjectBuilder().add("enabled", actif).build().toString();
        appel(jeton(), "PUT", USERS + uuid(id), corps);
    }

    private void attribuer(String jeton, String id, String role) {
        JsonValue definition = objet(appel(jeton, GET, "/roles/" + role, null));
        appel(jeton, POST, USERS + uuid(id) + ROLES_DU_COMPTE,
                Json.createArrayBuilder().add(definition).build().toString());
    }

    private String roleMetier(String jeton, String id) {
        return tableau(appel(jeton, GET, USERS + id + ROLES_DU_COMPTE, null))
                .getValuesAs(JsonObject.class).stream()
                .map(r -> r.getString("name"))
                .filter(NavigationMenuBuilder.ALL_ROLES::contains)
                .findFirst().orElse("");
    }

    private String jeton() {
        if (issuer == null || secret == null || secret.isBlank()) {
            throw new IllegalStateException("Administration Keycloak non configuree");
        }
        String formulaire = "grant_type=client_credentials&client_id=medicare-admin&client_secret="
                + URLEncoder.encode(secret, StandardCharsets.UTF_8);
        HttpRequest requete = HttpRequest.newBuilder(URI.create(issuer + "/protocol/openid-connect/token"))
                .timeout(DELAI)
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(formulaire))
                .build();
        return objet(envoyer(requete)).getString("access_token");
    }

    private HttpResponse<String> appel(String jeton, String methode, String chemin, String corps) {
        URI uri = URI.create(issuer.replace("/realms/", "/admin/realms/") + chemin);
        HttpRequest requete = HttpRequest.newBuilder(uri)
                .timeout(DELAI)
                .header("Authorization", "Bearer " + jeton)
                .header("Content-Type", JSON)
                .method(methode, corps == null ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(corps))
                .build();
        return envoyer(requete);
    }

    private HttpResponse<String> envoyer(HttpRequest requete) {
        try {
            HttpResponse<String> reponse = http.send(requete, HttpResponse.BodyHandlers.ofString());
            if (reponse.statusCode() >= 300) {
                throw new IllegalStateException("Keycloak a repondu " + reponse.statusCode());
            }
            return reponse;
        } catch (IOException e) {
            throw new IllegalStateException("Keycloak injoignable", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Appel Keycloak interrompu", e);
        }
    }

    private static String uuid(String id) {
        return UUID.fromString(id).toString();
    }

    private static JsonStructure lire(HttpResponse<String> reponse) {
        try (var lecteur = Json.createReader(new StringReader(reponse.body()))) {
            return lecteur.read();
        }
    }

    private static JsonObject objet(HttpResponse<String> reponse) {
        return lire(reponse).asJsonObject();
    }

    private static JsonArray tableau(HttpResponse<String> reponse) {
        return lire(reponse).asJsonArray();
    }
}
