package ma.upf.medicare.admin;

public class Utilisateur {
    private final String id;
    private final String identifiant;
    private final String role;
    private final boolean actif;

    public Utilisateur(String id, String identifiant, String role, boolean actif) {
        this.id = id;
        this.identifiant = identifiant;
        this.role = role;
        this.actif = actif;
    }

    public String getId() {
        return id;
    }

    public String getIdentifiant() {
        return identifiant;
    }

    public String getRole() {
        return role;
    }

    public boolean isActif() {
        return actif;
    }
}
