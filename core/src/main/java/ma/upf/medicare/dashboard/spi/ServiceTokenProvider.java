package ma.upf.medicare.dashboard.spi;

import java.util.Optional;

/**
 * Provides OAuth2/OIDC client-credentials Bearer tokens for inter-service calls
 * (Keycloak service-account-medicare-service).
 */
public interface ServiceTokenProvider {

    Optional<String> getAccessToken();
}
