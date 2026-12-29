package ma.upf.medicare.pharmacy.entity;

import jakarta.persistence.*;
import ma.upf.medicare.pharmacy.enums.TypeMouvement;
import java.time.Instant;

@Entity
@Table(name="mouvements_stock", indexes={@Index(name="idx_mvt_medicament_date",columnList="medicament_id,date_mouvement"),@Index(name="idx_mvt_lot_date",columnList="lot_id,date_mouvement")})
public class MouvementStock {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="medicament_id",nullable=false) private Medicament medicament;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="lot_id",nullable=false) private Lot lot;
 @Enumerated(EnumType.STRING) @Column(nullable=false,length=20) private TypeMouvement type;
 @Column(nullable=false) private int quantite;
 @Column(name="quantite_avant",nullable=false) private int quantiteAvant;
 @Column(name="quantite_apres",nullable=false) private int quantiteApres;
 @Column(name="date_mouvement",nullable=false) private Instant dateMouvement=Instant.now();
 @Column(length=500) private String motif;
 @Column(name="reference_operation",nullable=false,length=120) private String referenceOperation;
 @Column(name="reference_delivrance",length=120) private String referenceDelivrance;
 @Column(name="operateur",length=120) private String operateur;
 protected MouvementStock() {}
 public MouvementStock(Medicament m, Lot l, TypeMouvement t, int q, int avant, int apres, String motif, String operation, String delivrance, String operateur) { if(q<=0||avant<0||apres<0) throw new IllegalArgumentException("Quantités invalides"); this.medicament=m;this.lot=l;this.type=t;this.quantite=q;this.quantiteAvant=avant;this.quantiteApres=apres;this.motif=motif;this.referenceOperation=operation;this.referenceDelivrance=delivrance;this.operateur=operateur; }
 public Long getId(){return id;} public Medicament getMedicament(){return medicament;} public Lot getLot(){return lot;} public TypeMouvement getType(){return type;} public int getQuantite(){return quantite;} public int getQuantiteAvant(){return quantiteAvant;} public int getQuantiteApres(){return quantiteApres;} public Instant getDateMouvement(){return dateMouvement;} public String getMotif(){return motif;} public String getReferenceOperation(){return referenceOperation;} public String getReferenceDelivrance(){return referenceDelivrance;} public String getOperateur(){return operateur;}
}
