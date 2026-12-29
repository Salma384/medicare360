package ma.upf.medicare.agenda;

/** Ligne affichable dans une page : la JSP (EL 5.0) ne sait pas lire un record. */
public class Choix {
    private final Long id;
    private final String libelle;

    public Choix(Long id, String libelle) {
        this.id = id;
        this.libelle = libelle;
    }

    public Long getId() {
        return id;
    }

    public String getLibelle() {
        return libelle;
    }
}
