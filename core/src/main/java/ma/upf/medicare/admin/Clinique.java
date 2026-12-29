package ma.upf.medicare.admin;

import jakarta.persistence.*;

@Entity
public class Clinique {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @Column(nullable = false, unique = true)
    String nom;
    String ville;

    public Long getId() { return id; }
    public String getNom() { return nom; }
    public String getVille() { return ville; }
}
