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
    public Long getId() {
        return id;
    }}