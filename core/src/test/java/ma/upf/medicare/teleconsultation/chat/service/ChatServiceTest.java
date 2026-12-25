package ma.upf.medicare.teleconsultation.chat.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import ma.upf.medicare.teleconsultation.chat.model.ChatException;
import ma.upf.medicare.teleconsultation.chat.model.ChatException.ErrorCode;
import ma.upf.medicare.teleconsultation.chat.model.ChatHistoryPageDto;
import ma.upf.medicare.teleconsultation.chat.model.ChatMessageDto;
import ma.upf.medicare.teleconsultation.chat.model.ChatMessageEntity;
import ma.upf.medicare.teleconsultation.chat.model.TeleconsultationSessionDto;
import ma.upf.medicare.teleconsultation.chat.spi.TeleconsultationSessionAccessProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ChatServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-25T11:00:00Z");

    private EntityManager em;
    private TeleconsultationSessionAccessProvider accessProvider;
    private ChatService chatService;

    @BeforeEach
    void setUp() {
        ChatService.clearRateLimitsForTest();
        em = mock(EntityManager.class);
        accessProvider = mock(TeleconsultationSessionAccessProvider.class);
        chatService = new ChatService(em, accessProvider, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void persistsMessageBeforeReturningDto() {
        stubAuthorizedSession("cons-1", "patient1", "medecin1", true);

        ChatMessageDto dto = chatService.sendMessage("patient1", "PATIENT", "cons-1", "  Bonjour docteur  ");

        verify(em).persist(any(ChatMessageEntity.class));
        verify(em).flush();
        assertEquals("cons-1", dto.consultationId());
        assertEquals("patient1", dto.senderId());
        assertEquals("PATIENT", dto.senderRole());
        assertEquals("Bonjour docteur", dto.content());
        assertEquals(NOW, dto.sentAt());
    }

    @Test
    void rejectsInactiveConsultation() {
        stubAuthorizedSession("cons-inactive", "patient1", "medecin1", false);

        ChatException ex = assertThrows(
                ChatException.class,
                () -> chatService.sendMessage("patient1", "PATIENT", "cons-inactive", "Test"));
        assertEquals(ErrorCode.CONSULTATION_INACTIVE, ex.getErrorCode());
    }

    @Test
    void rejectsUnauthorizedUserAndInvalidRoles() {
        when(accessProvider.findAuthorizedSession("cons-1", "intruder", "PATIENT")).thenReturn(Optional.empty());

        ChatException unauth = assertThrows(
                ChatException.class,
                () -> chatService.sendMessage("intruder", "PATIENT", "cons-1", "Hello"));
        assertEquals(ErrorCode.NON_AUTORISE, unauth.getErrorCode());

        ChatException badRole = assertThrows(
                ChatException.class,
                () -> chatService.sendMessage("admin1", "ADMIN", "cons-1", "Hello"));
        assertEquals(ErrorCode.NON_AUTORISE, badRole.getErrorCode());

        ChatException noUser = assertThrows(
                ChatException.class,
                () -> chatService.sendMessage(null, "PATIENT", "cons-1", "Hello"));
        assertEquals(ErrorCode.NON_AUTHENTIFIE, noUser.getErrorCode());
    }

    @Test
    void rejectsBlankAndOversizedMessages() {
        stubAuthorizedSession("cons-1", "patient1", "medecin1", true);

        assertEquals(
                ErrorCode.MESSAGE_INVALIDE,
                assertThrows(ChatException.class,
                        () -> chatService.sendMessage("patient1", "PATIENT", "cons-1", "   ")).getErrorCode());

        String tooLong = "a".repeat(ChatService.MAX_MESSAGE_LENGTH + 1);
        assertEquals(
                ErrorCode.MESSAGE_INVALIDE,
                assertThrows(ChatException.class,
                        () -> chatService.sendMessage("patient1", "PATIENT", "cons-1", tooLong)).getErrorCode());
    }

    @Test
    void enforcesRateLimitPerConsultationAndSender() {
        stubAuthorizedSession("cons-rate", "patient1", "medecin1", true);

        for (int i = 0; i < ChatService.RATE_LIMIT_MAX_MESSAGES; i++) {
            chatService.sendMessage("patient1", "PATIENT", "cons-rate", "Message " + i);
        }

        ChatException limited = assertThrows(
                ChatException.class,
                () -> chatService.sendMessage("patient1", "PATIENT", "cons-rate", "Message overflow"));
        assertEquals(ErrorCode.FREQUENCE_DEPASSEE, limited.getErrorCode());
    }

    @Test
    @SuppressWarnings("unchecked")
    void returnsPaginatedChronologicalHistory() {
        stubAuthorizedSession("cons-1", "patient1", "medecin1", true);

        TypedQuery<Long> countQuery = mock(TypedQuery.class);
        TypedQuery<ChatMessageEntity> listQuery = mock(TypedQuery.class);

        when(em.createQuery(anyString(), eq(Long.class))).thenReturn(countQuery);
        when(countQuery.setParameter("cid", "cons-1")).thenReturn(countQuery);
        when(countQuery.getSingleResult()).thenReturn(3L);

        when(em.createQuery(anyString(), eq(ChatMessageEntity.class))).thenReturn(listQuery);
        when(listQuery.setParameter("cid", "cons-1")).thenReturn(listQuery);
        when(listQuery.setFirstResult(0)).thenReturn(listQuery);
        when(listQuery.setMaxResults(2)).thenReturn(listQuery);
        when(listQuery.getResultList()).thenReturn(List.of(
                new ChatMessageEntity("cons-1", "medecin1", "MEDECIN", "Bonjour, comment allez-vous ?", NOW.plusSeconds(5)),
                new ChatMessageEntity("cons-1", "patient1", "PATIENT", "Bonjour", NOW)
        ));

        ChatHistoryPageDto page = chatService.getHistory("patient1", "PATIENT", "cons-1", 0, 2);

        assertEquals(0, page.page());
        assertEquals(2, page.size());
        assertEquals(3L, page.totalMessages());
        assertTrue(page.hasMore());
        assertEquals(2, page.messages().size());
        assertEquals("Bonjour", page.messages().get(0).content());
        assertEquals("Bonjour, comment allez-vous ?", page.messages().get(1).content());
        assertFalse(page.messages().isEmpty());
    }

    @Test
    void defaultAccessProviderFailsClosedByDefault() {
        var provider = new ma.upf.medicare.teleconsultation.chat.spi.DefaultTeleconsultationSessionAccessProvider();
        assertTrue(provider.findAuthorizedSession("cons-1", "patient1", "PATIENT").isEmpty());
    }

    @Test
    void jsonMapperHandlesEscapedCharactersAndErrors() {
        String extracted = ChatJsonMapper.extractContent("{\"content\":\"Ligne 1\\n\\\"citation\\\"\"}");
        assertEquals("Ligne 1\n\"citation\"", extracted);
        assertTrue(ChatJsonMapper.toErrorEventJson("ERR", "bad \"input\"").contains("\\\"input\\\""));
    }

    @Test
    void handlesConcurrentMessageSendsSafely() throws Exception {
        stubAuthorizedSession("cons-conc", "medecin1", "medecin1", true);

        ExecutorService pool = Executors.newFixedThreadPool(4);
        try {
            List<Callable<ChatMessageDto>> tasks = java.util.stream.IntStream.range(0, 8)
                    .mapToObj(i -> (Callable<ChatMessageDto>) () ->
                            chatService.sendMessage("medecin1", "MEDECIN", "cons-conc", "Msg " + i))
                    .toList();
            List<Future<ChatMessageDto>> results = pool.invokeAll(tasks);
            for (Future<ChatMessageDto> f : results) {
                assertEquals("cons-conc", f.get().consultationId());
            }
        } finally {
            pool.shutdownNow();
        }
    }

    private void stubAuthorizedSession(String cid, String patientId, String medecinId, boolean active) {
        TeleconsultationSessionDto dto = new TeleconsultationSessionDto(
                cid, "rdv-1", patientId, "Patient Demo", medecinId, "Dr. Demo", active);
        when(accessProvider.findAuthorizedSession(cid, patientId, "PATIENT")).thenReturn(Optional.of(dto));
        when(accessProvider.findAuthorizedSession(cid, medecinId, "MEDECIN")).thenReturn(Optional.of(dto));
    }
}
