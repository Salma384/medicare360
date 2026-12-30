package ma.upf.medicare.pharmacy.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity @Table(name="propositions_commande",uniqueConstraints=@UniqueConstraint(name="uk_proposition_alerte",columnNames="alerte_id"),indexes=@Index(name="idx_proposition_medicament_date",columnList="medicament_id,date_creation"))
public class PropositionCommandeFournisseur {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="medicament_id",nullable=false) private Medicament medicament;
 @OneToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="alerte_id",nullable=false,unique=true) private AlerteStock alerte;
 @Column(name="quantite_proposee",nullable=false) private Integer quantiteProposee;
 @Column(name="date_creation",nullable=false,updatable=false) private Instant dateCreation=Instant.now();
 @Column(nullable=false,length=30) private String statut="PROPOSEE";
 protected PropositionCommandeFournisseur() {}
 public PropositionCommandeFournisseur(Medicament m,AlerteStock a,int q){if(m==null||a==null||q<=0)throw new IllegalArgumentException("Proposition invalide");medicament=m;alerte=a;quantiteProposee=q;}
 public Long getId(){return id;} public Medicament getMedicament(){return medicament;} public AlerteStock getAlerte(){return alerte;} public Integer getQuantiteProposee(){return quantiteProposee;} public Instant getDateCreation(){return dateCreation;} public String getStatut(){return statut;}
}
