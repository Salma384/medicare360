package ma.upf.medicare.billing.messaging;

import ma.upf.medicare.billing.service.FactureService;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class FacturationListener {

    private final FactureService factureService;

    public FacturationListener(FactureService factureService) {
        this.factureService = factureService;
    }

    @JmsListener(
            destination = "${billing.jms.events-topic:medicare.events}",
            containerFactory = "topicListenerFactory",
            subscription = "billing-medicare-events"
    )
    public void onEvenementFacturable(FacturationEvent event) {
        if (event == null || event.referenceOperation() == null || event.montantTotal() == null) {
            return;
        }
        factureService.genererFacture(
            event.referenceOperation(),
            event.referencePatient(),
            event.regime(),
            event.montantTotal()
        );
    }

    public record FacturationEvent(
        String eventId,
        String eventType,
        String referenceOperation,
        String referencePatient,
        String regime,
        BigDecimal montantTotal
    ) {}
}
