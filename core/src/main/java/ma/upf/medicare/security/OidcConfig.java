package ma.upf.medicare.security;

import jakarta.annotation.security.DeclareRoles;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Named;
import jakarta.security.enterprise.authentication.mechanism.http.OpenIdAuthenticationMechanismDefinition;

@OpenIdAuthenticationMechanismDefinition(
    providerURI = "${oidcConfig.issuer}",
    clientId = "medicare-core",
    clientSecret = "${oidcConfig.secret}",
    redirectURI = "${baseURL}/callback",
    redirectToOriginalResource = true
)
@DeclareRoles({"ADMIN", "MEDECIN", "INFIRMIER", "PHARMACIEN", "LABORANTIN", "COMPTABLE", "PATIENT"})
@Named("oidcConfig")
@ApplicationScoped
public class OidcConfig {
    public String getIssuer() {
        return System.getenv("OIDC_ISSUER");
    }

    public String getSecret() {
        return System.getenv("CORE_CLIENT_SECRET");
    }
}
