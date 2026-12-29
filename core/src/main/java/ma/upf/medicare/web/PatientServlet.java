package ma.upf.medicare.web;

import jakarta.annotation.Resource;
import jakarta.ejb.EJB;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.HttpConstraint;
import jakarta.servlet.annotation.ServletSecurity;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Validator;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import ma.upf.medicare.consultation.ConsultationException;
import ma.upf.medicare.consultation.HistoriqueService;
import ma.upf.medicare.dossier.DossierService;
import ma.upf.medicare.patient.PatientDTO;
import ma.upf.medicare.patient.PatientException;
import ma.upf.medicare.patient.PatientService;
import ma.upf.medicare.patient.RechercheDTO;
import ma.upf.medicare.security.AccesRefuseException;
import ma.upf.medicare.web.model.NavigationMenuBuilder;

@WebServlet("/patients")
@ServletSecurity(@HttpConstraint(rolesAllowed = {"ADMIN", "MEDECIN", "INFIRMIER"}))
public class PatientServlet extends HttpServlet {
    private static final Logger LOG = Logger.getLogger(PatientServlet.class.getName());
    private static final int TAILLE = 20;

    @EJB
    transient PatientService patients;
    @EJB
    transient DossierService dossiers;
    @EJB
    transient HistoriqueService historique;
    @Resource
    transient Validator validator;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) {
        afficher(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) {
        try {
            String suite = traiter(req);
            if (suite != null) {
                resp.sendRedirect(req.getRequestURI() + suite);
                return;
            }
        } catch (AccesRefuseException e) {
            erreur(resp, HttpServletResponse.SC_FORBIDDEN);
            return;
        } catch (PatientException | ConsultationException e) {
            req.setAttribute("erreur", e.getMessage());
        } catch (NumberFormatException | DateTimeParseException e) {
            req.setAttribute("saisieInvalide", true);
        } catch (IOException e) {
            LOG.log(Level.SEVERE, "Redirection impossible", e);
            erreur(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            return;
        }
        afficher(req, resp);
    }

    /** Renvoie la suite de l'adresse à afficher, ou null si la saisie est à corriger. */
    private String traiter(HttpServletRequest req) {
        String action = String.valueOf(req.getParameter("action"));
        if (action.equals("creer")) {
            PatientDTO dto = lire(req, null, 0);
            return dto == null ? null : "?ok=1&id=" + patients.creer(dto).id();
        }
        Long id = Long.valueOf(req.getParameter("id"));
        switch (action) {
            case "modifier" -> {
                PatientDTO dto = lire(req, id, Long.parseLong(req.getParameter("version")));
                if (dto == null) {
                    return null;
                }
                patients.modifier(id, dto);
            }
            case "archiver" -> {
                patients.archiver(id);
                return "?ok=1";
            }
            case "affecter" -> patients.affecterMedecin(id, Long.valueOf(req.getParameter("medecin")));
            case "service" -> patients.affecterService(id, texte(req, "service"));
            case "dossier" -> completer(req, id);
            case "hospitaliser" -> {
                String sortie = texte(req, "sortie");
                historique.hospitaliser(id, LocalDate.parse(req.getParameter("entree")),
                        sortie == null ? null : LocalDate.parse(sortie), texte(req, "motif"));
            }
            default -> throw new PatientException("Action inconnue");
        }
        return "?ok=1&id=" + id;
    }

    private void completer(HttpServletRequest req, Long id) {
        String valeur = req.getParameter("valeur");
        if (valeur == null || valeur.isBlank()) {
            throw new PatientException("La valeur est vide");
        }
        switch (String.valueOf(req.getParameter("type"))) {
            case "groupe" -> dossiers.definirGroupeSanguin(id, valeur.trim());
            case "antecedent" -> dossiers.ajouterAntecedent(id, valeur.trim());
            case "allergie" -> dossiers.ajouterAllergie(id, valeur.trim());
            case "traitement" -> dossiers.ajouterTraitement(id, valeur.trim());
            case "pathologie" -> dossiers.ajouterPathologie(id, valeur.trim());
            default -> throw new PatientException("Type inconnu");
        }
    }

    private PatientDTO lire(HttpServletRequest req, Long id, long version) {
        String naissance = texte(req, "dateNaissance");
        PatientDTO dto = new PatientDTO(id, version, texte(req, "cin"), texte(req, "nom"),
                texte(req, "prenom"), naissance == null ? null : LocalDate.parse(naissance),
                texte(req, "telephone"), texte(req, "email"), texte(req, "adresse"),
                texte(req, "mutuelle"), texte(req, "numeroAdherent"), false);
        if (validator.validate(dto).isEmpty()) {
            return dto;
        }
        req.setAttribute("saisieInvalide", true);
        return null;
    }

    private static String texte(HttpServletRequest req, String nom) {
        String valeur = req.getParameter(nom);
        return valeur == null || valeur.isBlank() ? null : valeur.trim();
    }

    private void afficher(HttpServletRequest req, HttpServletResponse resp) {
        try {
            var roles = NavigationMenuBuilder.resolveUserRoles(req);
            req.setAttribute("principalName", req.getUserPrincipal().getName());
            req.setAttribute("primaryRole", roles.getFirst());
            req.setAttribute("menuItems", NavigationMenuBuilder.buildMenu(roles));
            var locale = req.getSession().getAttribute("medicareLocale");
            req.setAttribute("currentLocale", locale instanceof Locale l ? l.getLanguage() : "fr");
            req.setAttribute("medecins", patients.medecins());
            charger(req);
            req.getRequestDispatcher("/WEB-INF/views/patients.jsp").forward(req, resp);
        } catch (AccesRefuseException e) {
            erreur(resp, HttpServletResponse.SC_FORBIDDEN);
        } catch (ServletException | IOException e) {
            LOG.log(Level.SEVERE, "Affichage des patients impossible", e);
            erreur(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        }
    }

    private void charger(HttpServletRequest req) {
        try {
            String id = texte(req, "id");
            if (id != null) {
                req.setAttribute("patient", vue(patients.consulter(Long.valueOf(id))));
            } else if (req.getParameter("nouveau") != null) {
                req.setAttribute("nouveau", true);
            } else if (req.getParameter("nom") != null) {
                String naissance = texte(req, "naissance");
                String medecin = texte(req, "medecin");
                String page = texte(req, "page");
                RechercheDTO recherche = new RechercheDTO(texte(req, "nom"), texte(req, "cin"),
                        naissance == null ? null : LocalDate.parse(naissance),
                        medecin == null ? null : Long.valueOf(medecin), texte(req, "pathologie"));
                int numero = page == null ? 0 : Integer.parseInt(page);
                List<Map<String, Object>> resultats = patients.rechercher(recherche, numero, TAILLE)
                        .stream().map(PatientServlet::vue).toList();
                req.setAttribute("resultats", resultats);
                req.setAttribute("page", numero);
                req.setAttribute("encore", resultats.size() == TAILLE);
            }
        } catch (PatientException e) {
            req.setAttribute("erreur", e.getMessage());
        } catch (NumberFormatException | DateTimeParseException e) {
            req.setAttribute("saisieInvalide", true);
        }
    }

    /** La JSP (EL 5.0) ne lit pas les records : on lui donne une table de valeurs. */
    private static Map<String, Object> vue(PatientDTO p) {
        var v = new java.util.HashMap<String, Object>();
        v.put("id", p.id());
        v.put("version", p.version());
        v.put("cin", p.cin());
        v.put("nom", p.nom());
        v.put("prenom", p.prenom());
        v.put("dateNaissance", p.dateNaissance());
        v.put("telephone", p.telephone());
        v.put("email", p.email());
        v.put("adresse", p.adresse());
        v.put("mutuelle", p.mutuelle());
        v.put("numeroAdherent", p.numeroAdherent());
        return v;
    }

    private void erreur(HttpServletResponse resp, int code) {
        try {
            resp.sendError(code);
        } catch (IOException e) {
            LOG.log(Level.SEVERE, "Envoi de l'erreur impossible", e);
        }
    }
}
