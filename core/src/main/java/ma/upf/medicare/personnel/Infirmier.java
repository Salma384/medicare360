package ma.upf.medicare.personnel;

import jakarta.persistence.Entity;

@Entity
public class Infirmier extends Personnel {
    String service;
}