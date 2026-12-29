package ma.upf.medicare.lab.entity;

import jakarta.persistence.*;
import ma.upf.medicare.lab.enums.StatutOutbox;
import java.time.Instant;

@Entity
@Table(name = "lab_outbox_events")
public class OutboxEvent {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_id", nullable = false, unique = true, length = 120)
    private String eventId;

    @Column(name = "event_type", nullable = false, length = 120)
    private String eventType;

    @Column(nullable = false, length = 200)
    private String destination;

    @Column(name = "payload_json", nullable = false, columnDefinition = "text")
    private String payloadJson;

    @Column(name = "correlation_id", length = 120)
    private String correlationId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutOutbox statut = StatutOutbox.EN_ATTENTE;

    @Column(name = "date_creation", nullable = false)
    private Instant dateCreation = Instant.now();

    protected OutboxEvent() {}

    public OutboxEvent(String eventId, String eventType, String destination, String payloadJson, String correlationId) {
        this.eventId = eventId;
        this.eventType = eventType;
        this.destination = destination;
        this.payloadJson = payloadJson;
        this.correlationId = correlationId;
    }

    public Long getId() { return id; }
    public String getEventId() { return eventId; }
    public String getEventType() { return eventType; }
    public String getDestination() { return destination; }
    public String getPayloadJson() { return payloadJson; }
    public String getCorrelationId() { return correlationId; }
    public StatutOutbox getStatut() { return statut; }
    public void marquerPublie() { this.statut = StatutOutbox.PUBLIE; }
}
