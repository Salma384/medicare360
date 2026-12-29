package ma.upf.medicare.pharmacy.scheduler;

import ma.upf.medicare.pharmacy.entity.OutboxEvent;
import ma.upf.medicare.pharmacy.enums.StatutOutbox;
import ma.upf.medicare.pharmacy.repository.OutboxEventRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.jms.core.MessagePostProcessor;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OutboxPublisherTest {

    @Mock
    private OutboxEventRepository outboxRepository;

    @Mock
    private JmsTemplate jmsTemplate;

    @Test
    void publierEvenementsEnAttente_succes_marquePublie() {
        OutboxEvent event = new OutboxEvent("evt-1", "StockFaibleDetecte", "stock.alerts", "{\"id\":1}", "ORD-1");
        when(outboxRepository.reserverAtraiter(any(), any())).thenReturn(List.of(event));

        OutboxPublisher publisher = new OutboxPublisher(outboxRepository, jmsTemplate, 50, 5);
        publisher.publierEvenementsEnAttente();

        verify(jmsTemplate).convertAndSend(eq("stock.alerts"), eq("{\"id\":1}"), any(MessagePostProcessor.class));
        assertEquals(StatutOutbox.PUBLIE, event.getStatut());
        assertEquals(1, event.getTentatives());
    }

    @Test
    void publierEvenementsEnAttente_echec_marqueEchec() {
        OutboxEvent event = new OutboxEvent("evt-2", "StockFaibleDetecte", "stock.alerts", "{\"id\":1}", "ORD-1");
        when(outboxRepository.reserverAtraiter(any(), any())).thenReturn(List.of(event));
        doThrow(new RuntimeException("Broker down")).when(jmsTemplate)
            .convertAndSend(anyString(), any(Object.class), any(MessagePostProcessor.class));

        OutboxPublisher publisher = new OutboxPublisher(outboxRepository, jmsTemplate, 50, 5);
        publisher.publierEvenementsEnAttente();

        assertEquals(StatutOutbox.ECHEC, event.getStatut());
        assertEquals(1, event.getTentatives());
        assertEquals("Broker down", event.getDerniereErreur());
    }
}
