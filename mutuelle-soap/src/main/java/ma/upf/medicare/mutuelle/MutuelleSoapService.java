package ma.upf.medicare.mutuelle;

import jakarta.jws.WebMethod;
import jakarta.jws.WebParam;
import jakarta.jws.WebService;
import java.math.BigDecimal;

@WebService(targetNamespace = "http://mutuelle.medicare.upf.ma/")
public interface MutuelleSoapService {

    @WebMethod
    RemboursementResultat calculerRemboursement(
        @WebParam(name = "referencePatient") String referencePatient,
        @WebParam(name = "regime") String regime,
        @WebParam(name = "montantPrestation") BigDecimal montantPrestation,
        @WebParam(name = "referenceOperation") String referenceOperation
    );

    class RemboursementResultat {
        private boolean eligible;
        private BigDecimal tauxApplique;
        private BigDecimal plafondAnnuel;
        private BigDecimal plafondRestant;
        private BigDecimal partMutuelle;
        private BigDecimal partPatient;
        private String referencePriseEnCharge;

        public RemboursementResultat() {}

        public RemboursementResultat(boolean eligible, BigDecimal tauxApplique, BigDecimal plafondAnnuel,
                                     BigDecimal plafondRestant, BigDecimal partMutuelle, BigDecimal partPatient,
                                     String referencePriseEnCharge) {
            this.eligible = eligible;
            this.tauxApplique = tauxApplique;
            this.plafondAnnuel = plafondAnnuel;
            this.plafondRestant = plafondRestant;
            this.partMutuelle = partMutuelle;
            this.partPatient = partPatient;
            this.referencePriseEnCharge = referencePriseEnCharge;
        }

        public boolean isEligible() { return eligible; }
        public void setEligible(boolean eligible) { this.eligible = eligible; }
        public boolean eligible() { return eligible; }

        public BigDecimal getTauxApplique() { return tauxApplique; }
        public void setTauxApplique(BigDecimal tauxApplique) { this.tauxApplique = tauxApplique; }
        public BigDecimal tauxApplique() { return tauxApplique; }

        public BigDecimal getPlafondAnnuel() { return plafondAnnuel; }
        public void setPlafondAnnuel(BigDecimal plafondAnnuel) { this.plafondAnnuel = plafondAnnuel; }
        public BigDecimal plafondAnnuel() { return plafondAnnuel; }

        public BigDecimal getPlafondRestant() { return plafondRestant; }
        public void setPlafondRestant(BigDecimal plafondRestant) { this.plafondRestant = plafondRestant; }
        public BigDecimal plafondRestant() { return plafondRestant; }

        public BigDecimal getPartMutuelle() { return partMutuelle; }
        public void setPartMutuelle(BigDecimal partMutuelle) { this.partMutuelle = partMutuelle; }
        public BigDecimal partMutuelle() { return partMutuelle; }

        public BigDecimal getPartPatient() { return partPatient; }
        public void setPartPatient(BigDecimal partPatient) { this.partPatient = partPatient; }
        public BigDecimal partPatient() { return partPatient; }

        public String getReferencePriseEnCharge() { return referencePriseEnCharge; }
        public void setReferencePriseEnCharge(String referencePriseEnCharge) { this.referencePriseEnCharge = referencePriseEnCharge; }
        public String referencePriseEnCharge() { return referencePriseEnCharge; }
    }
}
