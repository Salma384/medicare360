package ma.upf.medicare.billing.entity;

import jakarta.persistence.*;
import ma.upf.medicare.billing.enums.StatutFacture;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "factures", uniqueConstraints = {
    @UniqueConstraint(name = "uk_facture_ref_op", columnNames = "reference_operation")
})
public class Facture {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "reference_operation", nullable = false, length = 120)
    private String referenceOperation;

    @Column(name = "reference_patient", nullable = false, length = 120)
    private String referencePatient;

    @Column(name = "montant_total", nullable = false, precision = 12, scale = 2)
    private BigDecimal montantTotal;

    @Column(name = "part_mutuelle", nullable = false, precision = 12, scale = 2)
    private BigDecimal partMutuelle = BigDecimal.ZERO;

    @Column(name = "part_patient", nullable = false, precision = 12, scale = 2)
    private BigDecimal partPatient;

    @Column(name = "montant_paye", nullable = false, precision = 12, scale = 2)
    private BigDecimal montantPaye = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private StatutFacture statut;

    @Column(name = "date_creation", nullable = false)
    private Instant dateCreation = Instant.now();

    protected Facture() {}

    public Facture(String referenceOperation, String referencePatient, BigDecimal montantTotal,
                   BigDecimal partMutuelle, BigDecimal partPatient, StatutFacture statut) {
        this.referenceOperation = referenceOperation;
        this.referencePatient = referencePatient;
        this.montantTotal = montantTotal;
        this.partMutuelle = partMutuelle;
        this.partPatient = partPatient;
        this.statut = statut;
    }

    public Long getId() { return id; }
    public String getReferenceOperation() { return referenceOperation; }
    public String getReferencePatient() { return referencePatient; }
    public BigDecimal getMontantTotal() { return montantTotal; }
    public BigDecimal getPartMutuelle() { return partMutuelle; }
    public BigDecimal getPartPatient() { return partPatient; }
    public BigDecimal getMontantPaye() { return montantPaye; }
    public StatutFacture getStatut() { return statut; }
    public Instant getDateCreation() { return dateCreation; }

    public void appliquerTiersPayant(BigDecimal partMutuelle, BigDecimal partPatient) {
        this.partMutuelle = partMutuelle;
        this.partPatient = partPatient;
        this.statut = StatutFacture.EMISE;
    }

    public void enregistrerPaiement(BigDecimal montant) {
        if (montant == null || montant.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Montant de paiement invalide");
        }
        BigDecimal nouveauPaye = this.montantPaye.add(montant);
        if (nouveauPaye.compareTo(this.partPatient) > 0) {
            throw new IllegalArgumentException("Paiement supérieur au reste à payer");
        }
        this.montantPaye = nouveauPaye;
        this.statut = nouveauPaye.compareTo(this.partPatient) == 0
            ? StatutFacture.PAYEE : StatutFacture.PARTIELLEMENT_PAYEE;
    }
}
