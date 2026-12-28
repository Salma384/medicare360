package ma.upf.medicare.admin;

import jakarta.persistence.*;

@Entity
public class ServiceMedical {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @Column(nullable = false)
    String nom;
    @ManyToOne(optional = false)
    Clinique clinique;

    public String getNom() { return nom; }
    public Clinique getClinique() { return clinique; }
}
