package ma.upf.medicare.personnel;

import jakarta.persistence.Entity;

@Entity
public class Medecin extends Personnel {
    String specialite;
}