package ma.upf.medicare.teleconsultation.chat.ws;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import jakarta.websocket.CloseReason;
import jakarta.websocket.CloseReason.CloseCodes;
import jakarta.websocket.RemoteEndpoint;
import jakarta.websocket.Session;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import ma.upf.medicare.teleconsultation.chat.model.ChatException;
import ma.upf.medicare.teleconsultation.chat.model.ChatException.ErrorCode;
import ma.upf.medicare.teleconsultation.chat.model.ChatMessageDto;
import ma.upf.medicare.teleconsultation.chat.model.TeleconsultationSessionDto;
import ma.upf.medicare.teleconsultation.chat.service.ChatService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class TeleconsultationChatEndpointTest {

    private ChatService chatService;
    private ChatSessionRegistry registry;
    private TeleconsultationChatEndpoint endpoint;

    @BeforeEach
    void setUp() {
        chatService = mock(ChatService.class);
        registry = new ChatSessionRegistry();
        endpoint = new TeleconsultationChatEndpoint(chatService, registry);
    }

    @Test
    void rejectsUnauthenticatedOrInvalidOriginHandshakeOnOpen() throws Exception {
        Session session = mockSession(false, "patient1", "PATIENT");
        endpoint.onOpen(session, "cons-1");
        verify(session).close(argThat(r -> r.getCloseCode() == CloseCodes.VIOLATED_POLICY));

        Session noAuth = mockSession(true, null, null);
        endpoint.onOpen(noAuth, "cons-1");
        verify(noAuth).close(argThat(r -> r.getCloseCode() == CloseCodes.VIOLATED_POLICY));
    }

    @Test
    void rejectsInactiveConsultationOnOpen() throws Exception {
        Session session = mockSession(true, "patient1", "PATIENT");
        when(chatService.requireAuthorizedSession("cons-1", "patient1", "PATIENT"))
                .thenReturn(new TeleconsultationSessionDto(
                        "cons-1", "rdv-1", "patient1", "Patient 1", "med1", "Dr 1", false));

        endpoint.onOpen(session, "cons-1");

        verify(session).close(argThat(r -> r.getCloseCode() == CloseCodes.VIOLATED_POLICY));
        assertTrue(registry.getSessions("cons-1").isEmpty());
    }

    @Test
    void broadcastsOnlyToSameConsultationAndIgnoresSpoofedSenderInPayload() throws Exception {
        Session patSession = mockSession(true, "patient1", "PATIENT");
        Session medSession = mockSession(true, "med1", "MEDECIN");
        Session otherConsultSession = mockSession(true, "patient2", "PATIENT");

        RemoteEndpoint.Basic patRemote = mock(RemoteEndpoint.Basic.class);
        RemoteEndpoint.Basic medRemote = mock(RemoteEndpoint.Basic.class);
        RemoteEndpoint.Basic otherRemote = mock(RemoteEndpoint.Basic.class);
        when(patSession.getBasicRemote()).thenReturn(patRemote);
        when(medSession.getBasicRemote()).thenReturn(medRemote);
        when(otherConsultSession.getBasicRemote()).thenReturn(otherRemote);

        TeleconsultationSessionDto activeCons1 = new TeleconsultationSessionDto(
                "cons-1", "rdv-1", "patient1", "Patient 1", "med1", "Dr 1", true);
        TeleconsultationSessionDto activeCons2 = new TeleconsultationSessionDto(
                "cons-2", "rdv-2", "patient2", "Patient 2", "med2", "Dr 2", true);

        when(chatService.requireAuthorizedSession("cons-1", "patient1", "PATIENT")).thenReturn(activeCons1);
        when(chatService.requireAuthorizedSession("cons-1", "med1", "MEDECIN")).thenReturn(activeCons1);
        when(chatService.requireAuthorizedSession("cons-2", "patient2", "PATIENT")).thenReturn(activeCons2);

        endpoint.onOpen(patSession, "cons-1");
        endpoint.onOpen(medSession, "cons-1");
        endpoint.onOpen(otherConsultSession, "cons-2");

        // Spoofed senderId in client JSON must be ignored; ChatService receives "patient1"
        when(chatService.sendMessage("patient1", "PATIENT", "cons-1", "Bonjour"))
                .thenReturn(new ChatMessageDto(10L, "cons-1", "patient1", "PATIENT", "Bonjour", Instant.now()));

        endpoint.onMessage("{\"senderId\":\"med1\",\"content\":\"Bonjour\"}", patSession, "cons-1");

        verify(patRemote).sendText(argThat(s -> s.contains("\"senderId\":\"patient1\"") && s.contains("Bonjour")));
        verify(medRemote).sendText(argThat(s -> s.contains("\"senderId\":\"patient1\"") && s.contains("Bonjour")));
        verify(otherRemote, never()).sendText(any());

        endpoint.onClose(patSession, "cons-1");
        assertEquals(1, registry.getSessions("cons-1").size());

        endpoint.onError(medSession, new IllegalStateException("IO"), "cons-1");
        assertEquals(0, registry.getSessions("cons-1").size());
    }

    @Test
    void sendsErrorOnlyToSenderOnInvalidMessage() throws Exception {
        Session patSession = mockSession(true, "patient1", "PATIENT");
        RemoteEndpoint.Basic patRemote = mock(RemoteEndpoint.Basic.class);
        when(patSession.getBasicRemote()).thenReturn(patRemote);
        when(chatService.sendMessage("patient1", "PATIENT", "cons-1", ""))
                .thenThrow(new ChatException(ErrorCode.MESSAGE_INVALIDE, "Message vide"));

        endpoint.onMessage("{\"content\":\"\"}", patSession, "cons-1");

        verify(patRemote).sendText(argThat(s -> s.contains("\"type\":\"error\"") && s.contains("MESSAGE_INVALIDE")));
    }

    private static Session mockSession(Object originValid, String userId, String role) {
        Session s = mock(Session.class);
        Map<String, Object> props = new HashMap<>();
        props.put(ChatEndpointConfigurator.PROP_ORIGIN_VALID, originValid);
        if (userId != null) {
            props.put(ChatEndpointConfigurator.PROP_USER_ID, userId);
        }
        if (role != null) {
            props.put(ChatEndpointConfigurator.PROP_USER_ROLE, role);
        }
        when(s.getUserProperties()).thenReturn(props);
        when(s.isOpen()).thenReturn(true);
        return s;
    }
}
