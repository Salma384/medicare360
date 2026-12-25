package ma.upf.medicare.teleconsultation.chat.model;

import java.time.Instant;

/**
 * Immutable DTO representing a persisted teleconsultation chat message.
 */
public record ChatMessageDto(
        Long id,
        String consultationId,
        String senderId,
        String senderRole,
        String content,
        Instant sentAt
) {
    public static ChatMessageDto fromEntity(ChatMessageEntity entity) {
        return new ChatMessageDto(
                entity.getId(),
                entity.getConsultationId(),
                entity.getSenderId(),
                entity.getSenderRole(),
                entity.getContent(),
                entity.getSentAt()
        );
    }
}
