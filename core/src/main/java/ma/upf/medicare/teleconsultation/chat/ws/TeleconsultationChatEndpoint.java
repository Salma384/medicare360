package ma.upf.medicare.teleconsultation.chat.ws;

import jakarta.ejb.EJB;
import jakarta.websocket.CloseReason;
import jakarta.websocket.CloseReason.CloseCodes;
import jakarta.websocket.OnClose;
import jakarta.websocket.OnError;
import jakarta.websocket.OnMessage;
import jakarta.websocket.OnOpen;
import jakarta.websocket.Session;
import jakarta.websocket.server.PathParam;
import jakarta.websocket.server.ServerEndpoint;
import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;
import ma.upf.medicare.teleconsultation.chat.model.ChatException;
import ma.upf.medicare.teleconsultation.chat.model.ChatMessageDto;
import ma.upf.medicare.teleconsultation.chat.model.TeleconsultationSessionDto;
import ma.upf.medicare.teleconsultation.chat.service.ChatJsonMapper;
import ma.upf.medicare.teleconsultation.chat.service.ChatService;

/**
 * Real-time WebSocket endpoint for F-29 teleconsultation chat.
 * Authenticates via Keycloak handshake, verifies consultation ownership and EN_COURS status,
 * persists messages to PostgreSQL before broadcasting, and never logs message content.
 */
@ServerEndpoint(
        value = "/ws/teleconsultation/chat/{consultationId}",
        configurator = ChatEndpointConfigurator.class
)
public class TeleconsultationChatEndpoint {

    private static final Logger LOGGER = Logger.getLogger(TeleconsultationChatEndpoint.class.getName());

    @EJB
    private ChatService chatService;

    @EJB
    private ChatSessionRegistry sessionRegistry;

    public TeleconsultationChatEndpoint() {
    }

    TeleconsultationChatEndpoint(ChatService chatService, ChatSessionRegistry sessionRegistry) {
        this.chatService = chatService;
        this.sessionRegistry = sessionRegistry;
    }

    @OnOpen
    public void onOpen(Session session, @PathParam("consultationId") String consultationId) {
        Object originValid = session.getUserProperties().get(ChatEndpointConfigurator.PROP_ORIGIN_VALID);
        String userId = (String) session.getUserProperties().get(ChatEndpointConfigurator.PROP_USER_ID);
        String userRole = (String) session.getUserProperties().get(ChatEndpointConfigurator.PROP_USER_ROLE);

        if (!Boolean.TRUE.equals(originValid)) {
            closePolicy(session, "Origine WebSocket non autorisée");
            return;
        }
        if (userId == null || userId.isBlank() || userRole == null) {
            closePolicy(session, "Authentification requise");
            return;
        }

        try {
            TeleconsultationSessionDto authorized = chatService
                    .requireAuthorizedSession(consultationId, userId, userRole);
            if (!authorized.active()) {
                closePolicy(session, "Téléconsultation inactive");
                return;
            }
            session.getUserProperties().put("medicare.chat.consultationId", authorized.consultationId());
            sessionRegistry.register(authorized.consultationId(), session);
            LOGGER.log(Level.INFO, "WebSocket chat opened for consultation {0} by role {1}",
                    new Object[]{authorized.consultationId(), userRole});
        } catch (ChatException ex) {
            closePolicy(session, ex.getErrorCode().name());
        }
    }

    @OnMessage
    public void onMessage(
            String rawPayload,
            Session session,
            @PathParam("consultationId") String consultationId) {
        String userId = (String) session.getUserProperties().get(ChatEndpointConfigurator.PROP_USER_ID);
        String userRole = (String) session.getUserProperties().get(ChatEndpointConfigurator.PROP_USER_ROLE);
        String boundConsultationId = (String) session.getUserProperties().get("medicare.chat.consultationId");
        String targetConsultationId = boundConsultationId != null ? boundConsultationId : consultationId;

        String content = ChatJsonMapper.extractContent(rawPayload);
        if (content == null) {
            sendSafely(session, ChatJsonMapper.toErrorEventJson("MESSAGE_INVALIDE", "Format JSON invalide"));
            return;
        }

        try {
            // Persist first; broadcast only after successful database commit/flush.
            ChatMessageDto saved = chatService.sendMessage(userId, userRole, targetConsultationId, content);
            String eventJson = ChatJsonMapper.toMessageEventJson(saved);
            for (Session peer : sessionRegistry.getSessions(targetConsultationId)) {
                if (peer.isOpen()) {
                    sendSafely(peer, eventJson);
                }
            }
        } catch (ChatException ex) {
            sendSafely(session, ChatJsonMapper.toErrorEventJson(ex.getErrorCode().name(), ex.getMessage()));
        }
    }

    @OnClose
    public void onClose(Session session, @PathParam("consultationId") String consultationId) {
        String boundId = (String) session.getUserProperties().get("medicare.chat.consultationId");
        sessionRegistry.unregister(boundId != null ? boundId : consultationId, session);
    }

    @OnError
    public void onError(Session session, Throwable error, @PathParam("consultationId") String consultationId) {
        String boundId = session != null
                ? (String) session.getUserProperties().get("medicare.chat.consultationId")
                : null;
        if (session != null) {
            sessionRegistry.unregister(boundId != null ? boundId : consultationId, session);
        }
        LOGGER.log(Level.WARNING, "WebSocket chat error on consultation {0}: {1}",
                new Object[]{consultationId, error != null ? error.getClass().getSimpleName() : "unknown"});
    }

    private static void sendSafely(Session session, String payload) {
        if (session == null || !session.isOpen()) {
            return;
        }
        try {
            session.getBasicRemote().sendText(payload);
        } catch (IOException ex) {
            LOGGER.log(Level.FINE, "Failed to deliver WebSocket frame", ex);
        }
    }

    private static void closePolicy(Session session, String reason) {
        try {
            session.close(new CloseReason(CloseCodes.VIOLATED_POLICY, reason));
        } catch (IOException ignored) {
            // Ignore close failure
        }
    }
}
