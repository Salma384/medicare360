package ma.upf.medicare.teleconsultation.chat.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.Instant;

/**
 * JPA entity persisting teleconsultation chat messages in PostgreSQL.
 */
@Entity
@Table(
        name = "teleconsultation_chat_messages",
        indexes = {
            @Index(name = "idx_chat_consultation_sent", columnList = "consultation_id, sent_at, id")
        }
)
public class ChatMessageEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "consultation_id", nullable = false, length = 64)
    private String consultationId;

    @Column(name = "sender_id", nullable = false, length = 128)
    private String senderId;

    @Column(name = "sender_role", nullable = false, length = 32)
    private String senderRole;

    @Column(name = "content", nullable = false, length = 1000)
    private String content;

    @Column(name = "sent_at", nullable = false)
    private Instant sentAt;

    protected ChatMessageEntity() {
    }

    public ChatMessageEntity(
            String consultationId,
            String senderId,
            String senderRole,
            String content,
            Instant sentAt) {
        this.consultationId = consultationId;
        this.senderId = senderId;
        this.senderRole = senderRole;
        this.content = content;
        this.sentAt = sentAt;
    }

    public Long getId() {
        return id;
    }

    public String getConsultationId() {
        return consultationId;
    }

    public String getSenderId() {
        return senderId;
    }

    public String getSenderRole() {
        return senderRole;
    }

    public String getContent() {
        return content;
    }

    public Instant getSentAt() {
        return sentAt;
    }
}
