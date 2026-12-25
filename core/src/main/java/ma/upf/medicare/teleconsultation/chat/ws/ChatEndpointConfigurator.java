package ma.upf.medicare.teleconsultation.chat.ws;

import jakarta.websocket.HandshakeResponse;
import jakarta.websocket.server.HandshakeRequest;
import jakarta.websocket.server.ServerEndpointConfig;
import java.net.URI;
import java.security.Principal;
import java.util.List;
import java.util.Locale;

/**
 * Captures Keycloak-authenticated user identity/role and validates WebSocket Origin
 * during the HTTP upgrade handshake.
 */
public class ChatEndpointConfigurator extends ServerEndpointConfig.Configurator {

    public static final String PROP_USER_ID = "medicare.chat.userId";
    public static final String PROP_USER_ROLE = "medicare.chat.userRole";
    public static final String PROP_ORIGIN_VALID = "medicare.chat.originValid";

    @Override
    public boolean checkOrigin(String originHeaderValue) {
        return isSyntaxValidOrigin(originHeaderValue);
    }

    @Override
    public void modifyHandshake(
            ServerEndpointConfig sec,
            HandshakeRequest request,
            HandshakeResponse response) {
        Principal principal = request.getUserPrincipal();
        String userId = principal != null ? principal.getName() : null;
        String role = null;
        if (request.isUserInRole("MEDECIN")) {
            role = "MEDECIN";
        } else if (request.isUserInRole("PATIENT")) {
            role = "PATIENT";
        }

        String origin = firstHeader(request, "origin");
        String host = firstHeader(request, "host");
        boolean originMatchesHost = isOriginMatchingHost(origin, host);

        if (userId != null) {
            sec.getUserProperties().put(PROP_USER_ID, userId);
        }
        if (role != null) {
            sec.getUserProperties().put(PROP_USER_ROLE, role);
        }
        sec.getUserProperties().put(PROP_ORIGIN_VALID, originMatchesHost);
    }

    public static boolean isSyntaxValidOrigin(String origin) {
        if (origin == null || origin.isBlank()) {
            return false;
        }
        try {
            URI uri = URI.create(origin.trim());
            String scheme = uri.getScheme();
            return ("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme))
                    && uri.getHost() != null && !uri.getHost().isBlank();
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    public static boolean isOriginMatchingHost(String origin, String hostHeader) {
        if (!isSyntaxValidOrigin(origin) || hostHeader == null || hostHeader.isBlank()) {
            return false;
        }
        URI uri = URI.create(origin.trim());
        String originHost = uri.getHost().toLowerCase(Locale.ROOT);
        int originPort = uri.getPort();
        String expectedAuthority = originPort > 0 ? originHost + ":" + originPort : originHost;
        String normalizedHost = hostHeader.trim().toLowerCase(Locale.ROOT);
        return normalizedHost.equals(expectedAuthority) || normalizedHost.equals(originHost);
    }

    private static String firstHeader(HandshakeRequest request, String name) {
        for (var entry : request.getHeaders().entrySet()) {
            if (name.equalsIgnoreCase(entry.getKey())) {
                List<String> values = entry.getValue();
                if (values != null && !values.isEmpty()) {
                    return values.get(0);
                }
            }
        }
        return null;
    }
}
