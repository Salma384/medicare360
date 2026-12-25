package ma.upf.medicare.teleconsultation.chat.ws;

import jakarta.ejb.ConcurrencyManagement;
import jakarta.ejb.ConcurrencyManagementType;
import jakarta.ejb.Singleton;
import jakarta.websocket.Session;
import java.util.Collections;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Thread-safe registry isolating active WebSocket sessions per consultationId.
 */
@Singleton
@ConcurrencyManagement(ConcurrencyManagementType.BEAN)
public class ChatSessionRegistry {

    private final ConcurrentHashMap<String, Set<Session>> sessionsByConsultation = new ConcurrentHashMap<>();

    public void register(String consultationId, Session session) {
        if (consultationId == null || session == null) {
            return;
        }
        sessionsByConsultation
                .computeIfAbsent(consultationId, k -> ConcurrentHashMap.newKeySet())
                .add(session);
    }

    public void unregister(String consultationId, Session session) {
        if (consultationId == null || session == null) {
            return;
        }
        Set<Session> sessions = sessionsByConsultation.get(consultationId);
        if (sessions != null) {
            sessions.remove(session);
            if (sessions.isEmpty()) {
                sessionsByConsultation.remove(consultationId, sessions);
            }
        }
    }

    public Set<Session> getSessions(String consultationId) {
        if (consultationId == null) {
            return Set.of();
        }
        Set<Session> sessions = sessionsByConsultation.get(consultationId);
        return sessions == null ? Set.of() : Collections.unmodifiableSet(sessions);
    }
}
