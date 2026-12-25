package ma.upf.medicare.teleconsultation.chat.service;

import jakarta.ejb.Stateless;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import ma.upf.medicare.teleconsultation.chat.model.ChatException;
import ma.upf.medicare.teleconsultation.chat.model.ChatException.ErrorCode;
import ma.upf.medicare.teleconsultation.chat.model.ChatHistoryPageDto;
import ma.upf.medicare.teleconsultation.chat.model.ChatMessageDto;
import ma.upf.medicare.teleconsultation.chat.model.ChatMessageEntity;
import ma.upf.medicare.teleconsultation.chat.model.TeleconsultationSessionDto;
import ma.upf.medicare.teleconsultation.chat.spi.TeleconsultationSessionAccessProvider;

/**
 * Stateless EJB handling authorization, rate limiting, and PostgreSQL persistence
 * for F-29 teleconsultation chat messages. Never logs private message content.
 */
@Stateless
public class ChatService {

    public static final int MAX_MESSAGE_LENGTH = 1000;
    public static final int DEFAULT_PAGE_SIZE = 30;
    public static final int MAX_PAGE_SIZE = 100;
    public static final int RATE_LIMIT_MAX_MESSAGES = 10;
    public static final Duration RATE_LIMIT_WINDOW = Duration.ofSeconds(10);

    private static final Map<String, Deque<Instant>> RATE_BUCKETS = new ConcurrentHashMap<>();

    @PersistenceContext(unitName = "medicarePU")
    private EntityManager em;

    @Inject
    private TeleconsultationSessionAccessProvider accessProvider;

    private Clock clock = Clock.systemUTC();

    public ChatService() {
    }

    public ChatService(
            EntityManager em,
            TeleconsultationSessionAccessProvider accessProvider,
            Clock clock) {
        this.em = em;
        this.accessProvider = accessProvider;
        this.clock = clock;
    }

    /**
     * Validates, rate-limits, and persists a chat message before broadcast.
     */
    public ChatMessageDto sendMessage(
            String senderId,
            String senderRole,
            String consultationId,
            String rawContent) {
        TeleconsultationSessionDto session = requireAuthorizedSession(consultationId, senderId, senderRole);
        if (!session.active()) {
            throw new ChatException(
                    ErrorCode.CONSULTATION_INACTIVE,
                    "La téléconsultation n'est pas en cours");
        }

        String normalized = normalizeContent(rawContent);
        enforceRateLimit(consultationId, senderId);

        Instant now = clock.instant();
        ChatMessageEntity entity = new ChatMessageEntity(
                consultationId.trim(),
                senderId.trim(),
                senderRole,
                normalized,
                now
        );
        em.persist(entity);
        em.flush();
        return ChatMessageDto.fromEntity(entity);
    }

    /**
     * Returns chronologically ordered, paginated message history for an authorized participant.
     */
    public ChatHistoryPageDto getHistory(
            String userId,
            String userRole,
            String consultationId,
            int page,
            int size) {
        requireAuthorizedSession(consultationId, userId, userRole);

        int safePage = Math.max(0, page);
        int safeSize = size <= 0 ? DEFAULT_PAGE_SIZE : Math.min(size, MAX_PAGE_SIZE);

        Long total = em.createQuery(
                "SELECT COUNT(m) FROM ChatMessageEntity m WHERE m.consultationId = :cid",
                Long.class)
                .setParameter("cid", consultationId.trim())
                .getSingleResult();

        TypedQuery<ChatMessageEntity> query = em.createQuery(
                "SELECT m FROM ChatMessageEntity m WHERE m.consultationId = :cid "
                        + "ORDER BY m.sentAt DESC, m.id DESC",
                ChatMessageEntity.class);
        query.setParameter("cid", consultationId.trim());
        query.setFirstResult(safePage * safeSize);
        query.setMaxResults(safeSize);

        List<ChatMessageDto> messages = new ArrayList<>(query.getResultList().stream()
                .map(ChatMessageDto::fromEntity)
                .toList());
        Collections.reverse(messages);

        boolean hasMore = ((long) (safePage + 1) * safeSize) < total;
        return new ChatHistoryPageDto(consultationId.trim(), safePage, safeSize, total, hasMore, List.copyOf(messages));
    }

    /**
     * Verifies that the authenticated user is authorized for the given consultation.
     */
    public TeleconsultationSessionDto requireAuthorizedSession(
            String consultationId,
            String userId,
            String userRole) {
        if (userId == null || userId.isBlank()) {
            throw new ChatException(ErrorCode.NON_AUTHENTIFIE, "Utilisateur non authentifié");
        }
        if (!"MEDECIN".equals(userRole) && !"PATIENT".equals(userRole)) {
            throw new ChatException(ErrorCode.NON_AUTORISE, "Rôle non autorisé pour le chat");
        }
        if (consultationId == null || consultationId.isBlank()) {
            throw new ChatException(ErrorCode.NON_AUTORISE, "Identifiant de consultation manquant");
        }

        TeleconsultationSessionDto session = accessProvider
                .findAuthorizedSession(consultationId.trim(), userId.trim(), userRole)
                .orElseThrow(() -> new ChatException(
                        ErrorCode.NON_AUTORISE,
                        "Accès refusé à cette conversation"));

        boolean isParticipant = ("MEDECIN".equals(userRole) && userId.equals(session.medecinId()))
                || ("PATIENT".equals(userRole) && userId.equals(session.patientId()));
        if (!isParticipant) {
            throw new ChatException(ErrorCode.NON_AUTORISE, "Utilisateur non rattaché à cette consultation");
        }
        return session;
    }

    private static String normalizeContent(String rawContent) {
        if (rawContent == null) {
            throw new ChatException(ErrorCode.MESSAGE_INVALIDE, "Message vide");
        }
        String trimmed = rawContent.trim();
        if (trimmed.isEmpty() || trimmed.length() > MAX_MESSAGE_LENGTH) {
            throw new ChatException(
                    ErrorCode.MESSAGE_INVALIDE,
                    "Le message doit contenir entre 1 et " + MAX_MESSAGE_LENGTH + " caractères");
        }
        return trimmed;
    }

    private void enforceRateLimit(String consultationId, String senderId) {
        String key = consultationId + ":" + senderId;
        Instant now = clock.instant();
        Instant cutoff = now.minus(RATE_LIMIT_WINDOW);

        Deque<Instant> bucket = RATE_BUCKETS.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (bucket) {
            while (!bucket.isEmpty() && bucket.peekFirst().isBefore(cutoff)) {
                bucket.pollFirst();
            }
            if (bucket.size() >= RATE_LIMIT_MAX_MESSAGES) {
                throw new ChatException(
                        ErrorCode.FREQUENCE_DEPASSEE,
                        "Trop de messages envoyés, veuillez patienter quelques secondes");
            }
            bucket.addLast(now);
        }
    }

    static void clearRateLimitsForTest() {
        RATE_BUCKETS.clear();
    }
}
