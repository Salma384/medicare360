package ma.upf.medicare.pharmacy.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.time.LocalDate;

/**
 * Représente un lot physique d'un médicament disponible dans le stock de la pharmacie.
 */
@Entity
@Table(
    name = "lots",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_lots_medicament_numero",
            columnNames = {"medicament_id", "numero_lot"}
        )
    }
)
public class Lot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Le numéro de lot est obligatoire.")
    @Column(name = "numero_lot", nullable = false)
    private String numeroLot;

    @NotNull(message = "La date d'expiration est obligatoire.")
    @Column(name = "date_expiration", nullable = false)
    private LocalDate dateExpiration;

    @NotNull(message = "La quantité est obligatoire.")
    @PositiveOrZero(message = "La quantité doit être positive ou nulle.")
    @Column(nullable = false)
    private Integer quantite;

    @NotNull(message = "Le médicament associé est obligatoire.")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "medicament_id", nullable = false)
    private Medicament medicament;

    public Lot() {
    }

    public Long getId() {
        return id;
    }

    public String getNumeroLot() {
        return numeroLot;
    }

    public void setNumeroLot(String numeroLot) {
        this.numeroLot = numeroLot;
    }

    public LocalDate getDateExpiration() {
        return dateExpiration;
    }

    public void setDateExpiration(LocalDate dateExpiration) {
        this.dateExpiration = dateExpiration;
    }

    public Integer getQuantite() {
        return quantite;
    }

    public void setQuantite(Integer quantite) {
        this.quantite = quantite;
    }

    public Medicament getMedicament() {
        return medicament;
    }

    public void setMedicament(Medicament medicament) {
        this.medicament = medicament;
    }
}
