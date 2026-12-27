package ma.upf.medicare.consultation;

import jakarta.persistence.Embeddable;

@Embeddable
public class LigneOrdonnance {
    String medicament;
    String posologie;
    int dureeJours;
}
