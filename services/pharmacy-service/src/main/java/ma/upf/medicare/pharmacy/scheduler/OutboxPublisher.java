package ma.upf.medicare.pharmacy.scheduler;

import ma.upf.medicare.pharmacy.entity.OutboxEvent;
import ma.upf.medicare.pharmacy.enums.StatutOutbox;
import ma.upf.medicare.pharmacy.repository.OutboxEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.PageRequest;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/**
 * Publisher Outbox asynchrone avec garantie at-least-once vers ActiveMQ Artemis.
 */
@Component
@ConditionalOnProperty(name = "pharmacy.outbox.enabled", havingValue = "true", matchIfMissing = true)
public class OutboxPublisher {

    private static final Logger log = LoggerFactory.getLogger(OutboxPublisher.class);

    private final OutboxEventRepository outboxRepository;
    private final JmsTemplate jmsTemplate;
    private final int batchSize;
    private final int maxRetries;

    public OutboxPublisher(
            OutboxEventRepository outboxRepository,
            JmsTemplate jmsTemplate,
            @Value("${pharmacy.outbox.batch-size:50}") int batchSize,
            @Value("${pharmacy.outbox.max-retries:5}") int maxRetries) {
        this.outboxRepository = outboxRepository;
        this.jmsTemplate = jmsTemplate;
        this.batchSize = batchSize;
        this.maxRetries = maxRetries;
    }

    @Scheduled(fixedDelayString = "${pharmacy.outbox.fixed-delay:5000}")
    @Transactional
    public void publierEvenementsEnAttente() {
        List<OutboxEvent> events = outboxRepository.reserverAtraiter(
            List.of(StatutOutbox.EN_ATTENTE, StatutOutbox.ECHEC), PageRequest.of(0, batchSize));
        for (OutboxEvent event : events) {
            if (event.getTentatives() >= maxRetries) {
                continue;
            }
            event.marquerEnCours();
            try {
                jmsTemplate.convertAndSend(event.getDestination(), event.getPayloadJson(), message -> {
                    message.setStringProperty("eventId", event.getEventId());
                    message.setStringProperty("eventType", event.getEventType());
                    if (event.getCorrelationId() != null) {
                        message.setStringProperty("correlationId", event.getCorrelationId());
                    }
                    return message;
                });
                event.marquerPublie(Instant.now());
            } catch (Exception ex) {
                log.warn("Échec publication Outbox eventId={} (tentative={}): {}",
                    event.getEventId(), event.getTentatives(), ex.getMessage());
                event.marquerEchec(ex.getMessage());
            }
        }
    }
}
