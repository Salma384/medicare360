package ma.upf.medicare.lab.scheduler;

import ma.upf.medicare.lab.entity.OutboxEvent;
import ma.upf.medicare.lab.enums.StatutOutbox;
import ma.upf.medicare.lab.repository.OutboxEventRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.PageRequest;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@ConditionalOnProperty(name = "lab.outbox.enabled", havingValue = "true", matchIfMissing = true)
public class LabOutboxPublisher {

    private final OutboxEventRepository outbox;
    private final JmsTemplate jmsTemplate;

    public LabOutboxPublisher(OutboxEventRepository outbox, JmsTemplate jmsTemplate) {
        this.outbox = outbox;
        this.jmsTemplate = jmsTemplate;
    }

    @Scheduled(fixedDelayString = "${lab.outbox.fixed-delay:5000}")
    @Transactional
    public void publier() {
        for (OutboxEvent event : outbox.findByStatutOrderByDateCreationAscIdAsc(StatutOutbox.EN_ATTENTE, PageRequest.of(0, 50))) {
            jmsTemplate.execute(session -> {
                var payload = (tools.jackson.databind.node.ObjectNode)
                    new tools.jackson.databind.ObjectMapper().readTree(event.getPayloadJson());
                payload.put("eventId", event.getEventId());
                jakarta.jms.Destination destination = "medicare.events".equals(event.getDestination())
                    ? session.createTopic(event.getDestination()) : session.createQueue(event.getDestination());
                try (var producer = session.createProducer(destination)) {
                    producer.setDeliveryMode(jakarta.jms.DeliveryMode.PERSISTENT);
                    producer.send(session.createTextMessage(payload.toString()));
                }
                return null;
            });
            event.marquerPublie();
        }
    }
}
