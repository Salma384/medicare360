package ma.upf.medicare.billing.service;

import ma.upf.medicare.billing.entity.Facture;
import ma.upf.medicare.billing.enums.StatutFacture;
import ma.upf.medicare.billing.integration.MutuelleClient;
import ma.upf.medicare.billing.repository.FactureRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
public class FactureService {

    private final FactureRepository factures;
    private final MutuelleClient mutuelleClient;

    public FactureService(FactureRepository factures, MutuelleClient mutuelleClient) {
        this.factures = factures;
        this.mutuelleClient = mutuelleClient;
    }

    @Transactional
    public Facture genererFacture(String referenceOperation, String referencePatient, String regime, BigDecimal montantTotal) {
        return factures.findByReferenceOperation(referenceOperation).orElseGet(() -> {
            try {
                MutuelleClient.Remboursement remb = mutuelleClient.calculerRemboursement(
                    referencePatient, regime, montantTotal, referenceOperation);
                return factures.save(new Facture(
                    referenceOperation, referencePatient, montantTotal,
                    remb.partMutuelle(), remb.partPatient(), StatutFacture.EMISE));
            } catch (Exception ex) {
                return factures.save(new Facture(
                    referenceOperation, referencePatient, montantTotal,
                    BigDecimal.ZERO, montantTotal, StatutFacture.EN_ATTENTE_MUTUELLE));
            }
        });
    }

    @Transactional
    public Facture enregistrerPaiement(Long id, BigDecimal montant) {
        Facture f = factures.findByIdForUpdate(id).orElseThrow(() -> new IllegalArgumentException("Facture introuvable : " + id));
        f.enregistrerPaiement(montant);
        return factures.save(f);
    }

    @Transactional(readOnly = true)
    public Page<Facture> lister(Pageable pageable) {
        return factures.findAll(pageable);
    }
}
