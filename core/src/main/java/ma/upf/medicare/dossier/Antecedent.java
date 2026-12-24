package ma.upf.medicare.dossier;

import jakarta.persistence.*;

@Entity
public class Antecedent {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    String libelle;
}