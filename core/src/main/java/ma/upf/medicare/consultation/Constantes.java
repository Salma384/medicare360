package ma.upf.medicare.consultation;

import jakarta.persistence.Embeddable;

@Embeddable
public class Constantes {
    Double temperature;
    Integer tensionSystolique;
    Integer tensionDiastolique;
    Integer pouls;
    Double poids;
}
