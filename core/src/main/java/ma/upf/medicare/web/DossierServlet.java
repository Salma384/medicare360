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
import java.util.logging.Level;
import java.util.logging.Logger;
import ma.upf.medicare.dossier.DossierService;
import ma.upf.medicare.security.AccesRefuseException;
import ma.upf.medicare.security.DelegationService;

@WebServlet("/dossiers/*")
@ServletSecurity(@HttpConstraint(rolesAllowed = {"MEDECIN", "INFIRMIER"}))
public class DossierServlet extends HttpServlet {
    private static final Logger LOG = Logger.getLogger(DossierServlet.class.getName());

    @EJB
    transient DossierService dossiers;
    @EJB
    transient DelegationService delegations;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) {
        try {
            req.setAttribute("dossier", dossiers.consulter(identifiant(req)));
            req.getRequestDispatcher("/WEB-INF/views/dossier-acces.jsp").forward(req, resp);
        } catch (AccesRefuseException e) {
            erreur(resp, HttpServletResponse.SC_FORBIDDEN);
        } catch (NumberFormatException e) {
            erreur(resp, HttpServletResponse.SC_NOT_FOUND);
        } catch (ServletException | IOException e) {
            LOG.log(Level.SEVERE, "Affichage du dossier impossible", e);
            erreur(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) {
        try {
            delegations.deleguer(identifiant(req), req.getParameter("confrere"),
                    Integer.parseInt(req.getParameter("jours")));
            resp.sendRedirect(req.getRequestURI());
        } catch (AccesRefuseException e) {
            erreur(resp, HttpServletResponse.SC_FORBIDDEN);
        } catch (IOException e) {
            LOG.log(Level.SEVERE, "Redirection impossible", e);
            erreur(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        } catch (RuntimeException e) {
            erreur(resp, HttpServletResponse.SC_BAD_REQUEST);
        }
    }

    private void erreur(HttpServletResponse resp, int code) {
        try {
            resp.sendError(code);
        } catch (IOException e) {
            LOG.log(Level.SEVERE, "Envoi de l'erreur impossible", e);
        }
    }

    private Long identifiant(HttpServletRequest req) {
        String chemin = req.getPathInfo();
        return Long.valueOf(chemin == null ? "" : chemin.substring(1));
    }
}
