package ma.upf.medicare.teleconsultation.chat.model;

import java.util.List;

/**
 * Paginated chat history response DTO ordered chronologically.
 */
public record ChatHistoryPageDto(
        String consultationId,
        int page,
        int size,
        long totalMessages,
        boolean hasMore,
        List<ChatMessageDto> messages
) {
}
