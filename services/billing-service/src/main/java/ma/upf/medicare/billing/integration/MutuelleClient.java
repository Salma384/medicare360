package ma.upf.medicare.billing.integration;

import java.math.BigDecimal;

public interface MutuelleClient {
    Remboursement calculerRemboursement(String referencePatient, String regime, BigDecimal montant, String referenceOperation);
    record Remboursement(BigDecimal partMutuelle, BigDecimal partPatient) {}
}
