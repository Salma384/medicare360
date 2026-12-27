package ma.upf.medicare.dossier;

import jakarta.persistence.*;

/** Diagnostic CIM-10, partagé entre les dossiers (relation N-N). */
@Entity
@NamedQuery(name = "Pathologie.toutes", query = "SELECT p FROM Pathologie p")
public class Pathologie {
    @Id
    String code;
    String libelle;

    protected Pathologie() {
    }

    public Pathologie(String code, String libelle) {
        this.code = code;
        this.libelle = libelle;
    }

    public String getCode() {
        return code;
    }

    public String getLibelle() {
        return libelle;
    }
}
