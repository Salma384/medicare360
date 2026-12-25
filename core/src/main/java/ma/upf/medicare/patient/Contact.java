package ma.upf.medicare.patient;

import jakarta.persistence.Embeddable;

@Embeddable
public class Contact {
    String telephone;
    String email;
    String adresse;
}