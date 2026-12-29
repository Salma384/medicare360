package ma.upf.medicare.lab.entity;

import jakarta.persistence.*;
import ma.upf.medicare.lab.enums.NiveauResultat;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "resultats_analyse")
public class ResultatAnalyse {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "demande_id", nullable = false)
    private DemandeAnalyse demande;

    @Column(name = "code_parametre", nullable = false, length = 80)
    private String codeParametre;

    @Column(nullable = false, precision = 12, scale = 4)
    private BigDecimal valeur;

    @Column(nullable = false, length = 30)
    private String unite;

    @Column(name = "seuil_normal_min", precision = 12, scale = 4)
    private BigDecimal seuilNormalMin;

    @Column(name = "seuil_normal_max", precision = 12, scale = 4)
    private BigDecimal seuilNormalMax;

    @Column(name = "seuil_critique_min", precision = 12, scale = 4)
    private BigDecimal seuilCritiqueMin;

    @Column(name = "seuil_critique_max", precision = 12, scale = 4)
    private BigDecimal seuilCritiqueMax;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private NiveauResultat niveau;

    @Column(length = 500)
    private String commentaire;

    @Column(name = "date_saisie", nullable = false)
    private Instant dateSaisie = Instant.now();

    protected ResultatAnalyse() {}

    public ResultatAnalyse(DemandeAnalyse demande, String codeParametre, BigDecimal valeur, String unite,
                           BigDecimal seuilNormalMin, BigDecimal seuilNormalMax,
                           BigDecimal seuilCritiqueMin, BigDecimal seuilCritiqueMax,
                           NiveauResultat niveau, String commentaire) {
        this.demande = demande;
        this.codeParametre = codeParametre;
        this.valeur = valeur;
        this.unite = unite;
        this.seuilNormalMin = seuilNormalMin;
        this.seuilNormalMax = seuilNormalMax;
        this.seuilCritiqueMin = seuilCritiqueMin;
        this.seuilCritiqueMax = seuilCritiqueMax;
        this.niveau = niveau;
        this.commentaire = commentaire;
    }

    public Long getId() { return id; }
    public DemandeAnalyse getDemande() { return demande; }
    public String getCodeParametre() { return codeParametre; }
    public BigDecimal getValeur() { return valeur; }
    public String getUnite() { return unite; }
    public NiveauResultat getNiveau() { return niveau; }
    public String getCommentaire() { return commentaire; }
    public Instant getDateSaisie() { return dateSaisie; }
}
