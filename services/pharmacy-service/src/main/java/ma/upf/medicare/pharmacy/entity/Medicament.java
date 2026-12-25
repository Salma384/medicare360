package ma.upf.medicare.pharmacy.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

/**
 * Représente un médicament dans le catalogue de la pharmacie.
 */
@Entity
@Table(name = "medicaments")
public class Medicament {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Le code du médicament est obligatoire.")
    @Column(nullable = false, unique = true)
    private String code;

    @NotBlank(message = "Le nom du médicament est obligatoire.")
    @Column(nullable = false)
    private String nom;

    @NotBlank(message = "Le dosage du médicament est obligatoire.")
    @Column(nullable = false)
    private String dosage;

    @NotBlank(message = "La forme du médicament est obligatoire.")
    @Column(nullable = false)
    private String forme;

    @NotNull(message = "Le prix unitaire est obligatoire.")
    @PositiveOrZero(message = "Le prix unitaire doit être positif ou nul.")
    @Column(name = "prix_unitaire", nullable = false, precision = 10, scale = 2)
    private BigDecimal prixUnitaire;

    @NotNull(message = "Le seuil d'alerte est obligatoire.")
    @PositiveOrZero(message = "Le seuil d'alerte doit être positif ou nul.")
    @Column(name = "seuil_alerte", nullable = false)
    private Integer seuilAlerte;

    public Medicament() {
    }

    public Long getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getDosage() {
        return dosage;
    }

    public void setDosage(String dosage) {
        this.dosage = dosage;
    }

    public String getForme() {
        return forme;
    }

    public void setForme(String forme) {
        this.forme = forme;
    }

    public BigDecimal getPrixUnitaire() {
        return prixUnitaire;
    }

    public void setPrixUnitaire(BigDecimal prixUnitaire) {
        this.prixUnitaire = prixUnitaire;
    }

    public Integer getSeuilAlerte() {
        return seuilAlerte;
    }

    public void setSeuilAlerte(Integer seuilAlerte) {
        this.seuilAlerte = seuilAlerte;
    }
}
