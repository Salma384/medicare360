package ma.upf.medicare.web;

import jakarta.ejb.EJB;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.HttpConstraint;
import jakarta.servlet.annotation.ServletSecurity;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.logging.Level;
import java.util.logging.Logger;
import ma.upf.medicare.consultation.AnalyseService;
import ma.upf.medicare.consultation.ConsultationDTO;
import ma.upf.medicare.consultation.ConsultationException;
import ma.upf.medicare.consultation.ConsultationService;
import ma.upf.medicare.consultation.DemandeOrdonnance;
import ma.upf.medicare.consultation.LigneDTO;
import ma.upf.medicare.consultation.OrdonnanceService;
import ma.upf.medicare.consultation.ReferentielCache;
import ma.upf.medicare.security.AccesRefuseException;
import ma.upf.medicare.web.model.NavigationMenuBuilder;

@WebServlet("/consultations/*")
@ServletSecurity(@HttpConstraint(rolesAllowed = {"MEDECIN"}))
public class ConsultationServlet extends HttpServlet {
    private static final Logger LOG = Logger.getLogger(ConsultationServlet.class.getName());
    private static final String CONSULTATION = "consultation";

    @EJB
    transient ConsultationService consultations;
    @EJB
    transient OrdonnanceService ordonnances;
    @EJB
    transient AnalyseService analyses;
    @EJB
    transient ReferentielCache referentiel;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) {
        try {
            afficher(req, resp, patient(req));
        } catch (NumberFormatException e) {
            erreur(resp, HttpServletResponse.SC_NOT_FOUND);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) {
        try {
            Long patientId = patient(req);
            try {
                String suite = traiter(req, patientId);
                resp.sendRedirect(req.getRequestURI() + suite);
            } catch (ConsultationException e) {
                req.setAttribute("erreur", e.getMessage());
                afficher(req, resp, patientId);
            } catch (NumberFormatException e) {
                req.setAttribute("saisieInvalide", true);
                afficher(req, resp, patientId);
            }
        } catch (AccesRefuseException e) {
            erreur(resp, HttpServletResponse.SC_FORBIDDEN);
        } catch (NumberFormatException e) {
            erreur(resp, HttpServletResponse.SC_NOT_FOUND);
        } catch (IOException e) {
            LOG.log(Level.SEVERE, "Redirection impossible", e);
            erreur(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        }
    }

    /** Exécute l'action demandée et renvoie la suite de l'adresse de redirection. */
    private String traiter(HttpServletRequest req, Long patientId) {
        String action = String.valueOf(req.getParameter("action"));
        if (action.equals(CONSULTATION)) {
            Long id = consultations.creer(new ConsultationDTO(patientId, req.getParameter("motif"),
                    req.getParameter("examen"), decimal(req, "temperature"),
                    entier(req, "systolique"), entier(req, "diastolique"), entier(req, "pouls"),
                    decimal(req, "poids"), req.getParameter("code")));
            return "?consultation=" + id + "&ok=1";
        }
        Long id = Long.valueOf(req.getParameter(CONSULTATION));
        if (action.equals("ordonnance")) {
            Long ordonnance = ordonnances.prescrire(
                    new DemandeOrdonnance(id, lignes(req), req.getParameter("justification")));
            return "?consultation=" + id + "&ok=1&ordonnance=" + ordonnance;
        }
        if (action.equals("analyses")) {
            analyses.demander(id, String.valueOf(req.getParameter("examens")).lines()
                    .map(String::trim).filter(l -> !l.isEmpty()).toList());
            return "?consultation=" + id + "&ok=1";
        }
        throw new ConsultationException("Action inconnue");
    }

    private static List<LigneDTO> lignes(HttpServletRequest req) {
        String[] medicaments = req.getParameterValues("medicament");
        String[] posologies = req.getParameterValues("posologie");
        String[] durees = req.getParameterValues("duree");
        List<LigneDTO> lignes = new ArrayList<>();
        if (medicaments == null || posologies == null || durees == null
                || posologies.length != medicaments.length || durees.length != medicaments.length) {
            return lignes;
        }
        for (int i = 0; i < medicaments.length; i++) {
            if (!medicaments[i].isBlank()) {
                lignes.add(new LigneDTO(medicaments[i].trim(), posologies[i].trim(),
                        Integer.parseInt(durees[i].trim())));
            }
        }
        return lignes;
    }

    private static Double decimal(HttpServletRequest req, String nom) {
        String v = req.getParameter(nom);
        return v == null || v.isBlank() ? null : Double.valueOf(v.trim().replace(',', '.'));
    }

    private static Integer entier(HttpServletRequest req, String nom) {
        String v = req.getParameter(nom);
        return v == null || v.isBlank() ? null : Integer.valueOf(v.trim());
    }

    private static Long nombre(String valeur) {
        return valeur == null ? null : Long.valueOf(valeur);
    }

    private static Long patient(HttpServletRequest req) {
        String chemin = req.getPathInfo();
        return Long.valueOf(chemin == null ? "" : chemin.substring(1));
    }

    private void afficher(HttpServletRequest req, HttpServletResponse resp, Long patientId) {
        try {
            var roles = NavigationMenuBuilder.resolveUserRoles(req);
            req.setAttribute("principalName", req.getUserPrincipal().getName());
            req.setAttribute("primaryRole", roles.getFirst());
            req.setAttribute("menuItems", NavigationMenuBuilder.buildMenu(roles));
            var locale = req.getSession().getAttribute("medicareLocale");
            req.setAttribute("currentLocale", locale instanceof Locale l ? l.getLanguage() : "fr");
            req.setAttribute("patientId", patientId);
            req.setAttribute("codes", referentiel.codes());
            req.setAttribute("consultationId", nombre(req.getParameter(CONSULTATION)));
            req.setAttribute("ordonnanceId", nombre(req.getParameter("ordonnance")));
            req.getRequestDispatcher("/WEB-INF/views/consultation.jsp").forward(req, resp);
        } catch (ServletException | IOException e) {
            LOG.log(Level.SEVERE, "Affichage de la consultation impossible", e);
            erreur(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        }
    }

    private void erreur(HttpServletResponse resp, int code) {
        try {
            resp.sendError(code);
        } catch (IOException e) {
            LOG.log(Level.SEVERE, "Envoi de l'erreur impossible", e);
        }
    }
}
