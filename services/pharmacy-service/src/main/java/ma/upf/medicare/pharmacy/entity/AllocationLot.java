package ma.upf.medicare.pharmacy.entity;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity @Table(name="allocations_lot",indexes=@Index(name="idx_allocation_ligne",columnList="ligne_delivrance_id"))
public class AllocationLot {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="ligne_delivrance_id",nullable=false) private LigneDelivrance ligneDelivrance;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="lot_id",nullable=false) private Lot lot;
 @Column(name="numero_lot_historique",nullable=false,length=120) private String numeroLotHistorique;
 @Column(name="date_expiration_historique",nullable=false) private LocalDate dateExpirationHistorique;
 @Column(name="quantite_prelevee",nullable=false) private int quantitePrelevee;
 protected AllocationLot() {}
 public AllocationLot(LigneDelivrance ligne,Lot lot,int q){if(ligne==null||lot==null||q<=0)throw new IllegalArgumentException("Allocation invalide");ligneDelivrance=ligne;this.lot=lot;numeroLotHistorique=lot.getNumeroLot();dateExpirationHistorique=lot.getDateExpiration();quantitePrelevee=q;}
 public Long getId(){return id;} public LigneDelivrance getLigneDelivrance(){return ligneDelivrance;} public Lot getLot(){return lot;} public String getNumeroLotHistorique(){return numeroLotHistorique;} public LocalDate getDateExpirationHistorique(){return dateExpirationHistorique;} public int getQuantitePrelevee(){return quantitePrelevee;}
}
