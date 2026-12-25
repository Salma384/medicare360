package ma.upf.medicare.dossier;

import jakarta.persistence.*;

@Entity
public class Traitement {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    String libelle;
}