package ma.upf.medicare.patient;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import ma.upf.medicare.personnel.Medecin;

@Entity
@NamedQuery(name = "Patient.compterParCin",
        query = "SELECT COUNT(p) FROM Patient p WHERE p.cin = :cin")
public class Patient {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @Version
    long version;
    @Column(nullable = false, unique = true, length = 20)
    String cin;
    @Column(nullable = false)
    String nom;
    @Column(nullable = false)
    String prenom;
    LocalDate dateNaissance;
    @Embedded
    Contact contact = new Contact();
    String mutuelle;
    String numeroAdherent;
    @ManyToOne(fetch = FetchType.LAZY)
    Medecin medecinTraitant;
    boolean archive;
    /** S-06 : service d'hospitalisation, compare a celui de l'infirmier. */
    String service;
    @Column(unique = true)
    String login;
    LocalDateTime creeLe;

    @PrePersist
    void avantInsertion() {
        creeLe = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }
}
