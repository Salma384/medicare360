package ma.upf.medicare.pharmacy.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name="delivrances",uniqueConstraints={@UniqueConstraint(name="uk_delivrance_ordre_idempotence",columnNames={"reference_ordonnance","cle_idempotence"})},indexes=@Index(name="idx_delivrance_ordonnance",columnList="reference_ordonnance"))
public class Delivrance {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(name="reference_ordonnance",nullable=false,length=120) private String referenceOrdonnance;
 @Column(name="cle_idempotence",nullable=false,length=120) private String cleIdempotence;
 @Column(name="date_delivrance",nullable=false) private Instant dateDelivrance=Instant.now();
 @Column(name="reference_patient",length=120) private String referencePatient;
 @Column(name="reference_pharmacien",length=120) private String referencePharmacien;
 @OneToMany(mappedBy="delivrance",cascade=CascadeType.ALL,orphanRemoval=true) private List<LigneDelivrance> lignes=new ArrayList<>();
 protected Delivrance() {}
 public Delivrance(String ref,String cle,String patient,String pharmacien){if(ref==null||ref.isBlank()||cle==null||cle.isBlank())throw new IllegalArgumentException("Référence et clé obligatoires");referenceOrdonnance=ref;cleIdempotence=cle;referencePatient=patient;referencePharmacien=pharmacien;}
 public Long getId(){return id;} public String getReferenceOrdonnance(){return referenceOrdonnance;} public String getCleIdempotence(){return cleIdempotence;} public Instant getDateDelivrance(){return dateDelivrance;} public List<LigneDelivrance> getLignes(){return lignes;} public void ajouterLigne(LigneDelivrance l){l.setDelivrance(this);lignes.add(l);}
}
