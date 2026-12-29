package ma.upf.medicare.personnel;

/** Fiche metier creee en meme temps que le compte d'un soignant. */
public final class Fiches {

    private Fiches() {
    }

    public static boolean requise(String role) {
        return "MEDECIN".equals(role) || "INFIRMIER".equals(role);
    }

    /** affectation : la specialite d'un medecin ou le service d'un infirmier. */
    public static Personnel creer(String role, String login, String prenom, String nom, String affectation) {
        Personnel fiche;
        if ("MEDECIN".equals(role)) {
            Medecin medecin = new Medecin();
            medecin.specialite = affectation;
            fiche = medecin;
        } else {
            Infirmier infirmier = new Infirmier();
            infirmier.service = affectation;
            fiche = infirmier;
        }
        fiche.login = login;
        fiche.prenom = prenom;
        fiche.nom = nom;
        return fiche;
    }
}
