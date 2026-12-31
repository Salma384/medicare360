package ma.upf.medicare.billing.scheduler;

import ma.upf.medicare.billing.entity.Facture;
import ma.upf.medicare.billing.enums.StatutFacture;
import ma.upf.medicare.billing.integration.MutuelleClient;
import ma.upf.medicare.billing.repository.FactureRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@ConditionalOnProperty(name = "billing.mutuelle.retry-enabled", havingValue = "true", matchIfMissing = true)
public class MutuelleRetryScheduler {

    private final FactureRepository factures;
    private final MutuelleClient mutuelleClient;

    public MutuelleRetryScheduler(FactureRepository factures, MutuelleClient mutuelleClient) {
        this.factures = factures;
        this.mutuelleClient = mutuelleClient;
    }

    @Scheduled(fixedDelayString = "${billing.mutuelle.retry-delay:30000}")
    @Transactional
    public void recalculerFacturesEnAttente() {
        for (Facture f : factures.findByStatut(StatutFacture.EN_ATTENTE_MUTUELLE)) {
            try {
                MutuelleClient.Remboursement remb = mutuelleClient.calculerRemboursement(
                    f.getReferencePatient(), "STANDARD", f.getMontantTotal(), f.getReferenceOperation());
                f.appliquerTiersPayant(remb.partMutuelle(), remb.partPatient());
                factures.save(f);
            } catch (Exception ignored) {
                // Mutuelle toujours indisponible, sera retenté au prochain cycle
            }
        }
    }
}
