package ma.upf.medicare.pharmacy.entity;

import jakarta.persistence.*;
import ma.upf.medicare.pharmacy.enums.StatutAlerte;
import ma.upf.medicare.pharmacy.enums.TypeAlerte;
import java.time.Instant;

@Entity
@Table(name="alertes_stock", indexes={
 @Index(name="idx_alerte_medicament_statut",columnList="medicament_id,statut"),
 @Index(name="idx_alerte_type_statut",columnList="type,statut"),
 @Index(name="idx_alerte_creation",columnList="date_creation")})
public class AlerteStock {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Enumerated(EnumType.STRING) @Column(nullable=false,length=30) private TypeAlerte type;
 @Enumerated(EnumType.STRING) @Column(nullable=false,length=30) private StatutAlerte statut=StatutAlerte.ACTIVE;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="medicament_id",nullable=false) private Medicament medicament;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="lot_id") private Lot lot;
 @Column(name="stock_constate",nullable=false) private Long stockConstate;
 @Column(name="seuil_alerte") private Integer seuilAlerte;
 @Column(nullable=false,length=500) private String message;
 @Column(name="date_expiration") private java.time.LocalDate dateExpiration;
 @Column(name="date_creation",nullable=false,updatable=false) private Instant dateCreation=Instant.now();
 @Column(name="date_derniere_detection",nullable=false) private Instant dateDerniereDetection=Instant.now();
 @Column(name="date_traitement") private Instant dateTraitement;
 protected AlerteStock() {}
 public AlerteStock(TypeAlerte type,Medicament medicament,Lot lot,Long stock,Integer seuil,String message,java.time.LocalDate expiration){if(type==null||medicament==null||stock==null||stock<0||message==null||message.isBlank())throw new IllegalArgumentException("Alerte invalide");this.type=type;this.medicament=medicament;this.lot=lot;stockConstate=stock;seuilAlerte=seuil;this.message=message;dateExpiration=expiration;}
 public void prendreEnCompte(){if(statut==StatutAlerte.RESOLUE)throw new IllegalStateException("Alerte déjà résolue");statut=StatutAlerte.PRISE_EN_COMPTE;dateTraitement=Instant.now();}
 public void resoudre(){statut=StatutAlerte.RESOLUE;dateTraitement=Instant.now();}
 public void detecterDeNouveau(Long stock,Instant date){if(statut==StatutAlerte.RESOLUE)throw new IllegalStateException("Alerte résolue");if(stock==null||stock<0)throw new IllegalArgumentException("Stock invalide");stockConstate=stock;dateDerniereDetection=date;}
 public Long getId(){return id;} public TypeAlerte getType(){return type;} public StatutAlerte getStatut(){return statut;} public Medicament getMedicament(){return medicament;} public Lot getLot(){return lot;} public Long getStockConstate(){return stockConstate;} public Integer getSeuilAlerte(){return seuilAlerte;} public String getMessage(){return message;} public java.time.LocalDate getDateExpiration(){return dateExpiration;} public Instant getDateCreation(){return dateCreation;} public Instant getDateDerniereDetection(){return dateDerniereDetection;} public Instant getDateTraitement(){return dateTraitement;}
}
