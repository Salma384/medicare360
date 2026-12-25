package ma.upf.medicare.teleconsultation.chat.ws;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import jakarta.websocket.HandshakeResponse;
import jakarta.websocket.server.HandshakeRequest;
import jakarta.websocket.server.ServerEndpointConfig;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ChatEndpointConfiguratorTest {

    @Test
    void validatesOriginSyntaxAndHostMatch() {
        ChatEndpointConfigurator configurator = new ChatEndpointConfigurator();

        assertTrue(configurator.checkOrigin("https://medicare.local:8443"));
        assertFalse(configurator.checkOrigin(null));
        assertFalse(configurator.checkOrigin("ftp://evil.example"));

        assertTrue(ChatEndpointConfigurator.isOriginMatchingHost("http://localhost:8080", "localhost:8080"));
        assertFalse(ChatEndpointConfigurator.isOriginMatchingHost("https://evil.example", "localhost:8080"));
    }

    @Test
    void capturesAuthenticatedPrincipalAndRoleOnHandshake() {
        ChatEndpointConfigurator configurator = new ChatEndpointConfigurator();
        ServerEndpointConfig sec = mock(ServerEndpointConfig.class);
        Map<String, Object> props = new HashMap<>();
        when(sec.getUserProperties()).thenReturn(props);
        HandshakeRequest req = mock(HandshakeRequest.class);
        HandshakeResponse resp = mock(HandshakeResponse.class);

        when(req.getUserPrincipal()).thenReturn(() -> "medecin1");
        when(req.isUserInRole("MEDECIN")).thenReturn(true);
        when(req.getHeaders()).thenReturn(Map.of(
                "Origin", List.of("http://127.0.0.1:8080"),
                "Host", List.of("127.0.0.1:8080")
        ));

        configurator.modifyHandshake(sec, req, resp);

        assertEquals("medecin1", sec.getUserProperties().get(ChatEndpointConfigurator.PROP_USER_ID));
        assertEquals("MEDECIN", sec.getUserProperties().get(ChatEndpointConfigurator.PROP_USER_ROLE));
        assertEquals(Boolean.TRUE, sec.getUserProperties().get(ChatEndpointConfigurator.PROP_ORIGIN_VALID));
    }
}
