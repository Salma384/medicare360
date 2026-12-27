package ma.upf.medicare.personnel;

import jakarta.persistence.*;

@Entity
@Inheritance(strategy = InheritanceType.JOINED)
public abstract class Personnel {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @Column(nullable = false)
    String nom;
    String prenom;
    @Column(unique = true)
    String login;
    public String getNomComplet() {
        return prenom == null ? nom : prenom + " " + nom;
    }

    public Long getId() {
        return id;
    }}