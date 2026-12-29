package ma.upf.medicare.lab.entity;

import jakarta.persistence.*;
import ma.upf.medicare.lab.enums.StatutAnalyse;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "demandes_analyse", uniqueConstraints = {
    @UniqueConstraint(name = "uk_demande_ref", columnNames = "reference_demande")
})
public class DemandeAnalyse {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "reference_demande", nullable = false, length = 120)
    private String referenceDemande;

    @Column(name = "reference_patient", nullable = false, length = 120)
    private String referencePatient;

    @Column(name = "reference_medecin", nullable = false, length = 120)
    private String referenceMedecin;

    @Column(name = "reference_consultation", length = 120)
    private String referenceConsultation;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private StatutAnalyse statut = StatutAnalyse.DEMANDEE;

    @Column(name = "date_demande", nullable = false)
    private Instant dateDemande = Instant.now();

    @OneToMany(mappedBy = "demande", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ResultatAnalyse> resultats = new ArrayList<>();

    protected DemandeAnalyse() {}

    public DemandeAnalyse(String referenceDemande, String referencePatient, String referenceMedecin, String referenceConsultation) {
        this.referenceDemande = referenceDemande;
        this.referencePatient = referencePatient;
        this.referenceMedecin = referenceMedecin;
        this.referenceConsultation = referenceConsultation;
    }

    public Long getId() { return id; }
    public String getReferenceDemande() { return referenceDemande; }
    public String getReferencePatient() { return referencePatient; }
    public String getReferenceMedecin() { return referenceMedecin; }
    public String getReferenceConsultation() { return referenceConsultation; }
    public StatutAnalyse getStatut() { return statut; }
    public void setStatut(StatutAnalyse statut) { this.statut = statut; }
    public Instant getDateDemande() { return dateDemande; }
    public List<ResultatAnalyse> getResultats() { return resultats; }
}
