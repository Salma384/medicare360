package ma.upf.medicare.pharmacy.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Entity @Table(name="lignes_delivrance",indexes=@Index(name="idx_ligne_delivrance_parent",columnList="delivrance_id"))
public class LigneDelivrance {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="delivrance_id",nullable=false) private Delivrance delivrance;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="medicament_id",nullable=false) private Medicament medicament;
 @Column(name="quantite_demandee",nullable=false) private int quantiteDemandee;
 @Column(name="quantite_delivree",nullable=false) private int quantiteDelivree;
 @Column(name="prix_unitaire_historique",precision=10,scale=2) private BigDecimal prixUnitaireHistorique;
 @Column(name="montant_ligne",precision=12,scale=2) private BigDecimal montantLigne;
 @OneToMany(mappedBy="ligneDelivrance",cascade=CascadeType.ALL,orphanRemoval=true) private List<AllocationLot> allocations=new ArrayList<>();
 protected LigneDelivrance() {}
 public LigneDelivrance(Medicament m,int demande,int delivree,BigDecimal prix){if(m==null||demande<=0||delivree<=0||delivree>demande)throw new IllegalArgumentException("Ligne de délivrance invalide");medicament=m;quantiteDemandee=demande;quantiteDelivree=delivree;prixUnitaireHistorique=prix;montantLigne=prix==null?null:prix.multiply(BigDecimal.valueOf(delivree));}
 void setDelivrance(Delivrance d){delivrance=d;} public void ajouterAllocation(AllocationLot a){allocations.add(a);} public Long getId(){return id;} public Delivrance getDelivrance(){return delivrance;} public Medicament getMedicament(){return medicament;} public int getQuantiteDemandee(){return quantiteDemandee;} public int getQuantiteDelivree(){return quantiteDelivree;} public BigDecimal getPrixUnitaireHistorique(){return prixUnitaireHistorique;} public BigDecimal getMontantLigne(){return montantLigne;} public List<AllocationLot> getAllocations(){return allocations;}
}
