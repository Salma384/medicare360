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
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import ma.upf.medicare.admin.UtilisateurService;
import ma.upf.medicare.web.model.NavigationMenuBuilder;

@WebServlet("/admin/utilisateurs")
@ServletSecurity(@HttpConstraint(rolesAllowed = "ADMIN"))
public class UtilisateurServlet extends HttpServlet {
    private static final Logger LOG = Logger.getLogger(UtilisateurServlet.class.getName());

    @EJB
    transient UtilisateurService service;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) {
        try {
            try {
                req.setAttribute("utilisateurs", service.lister(req.getParameter("recherche")));
            } catch (RuntimeException e) {
                LOG.log(Level.SEVERE, "Liste des comptes indisponible", e);
                req.setAttribute("utilisateurs", List.of());
                req.setAttribute("erreur", "Keycloak est indisponible ou mal configuré.");
            }
            req.setAttribute("roles", NavigationMenuBuilder.ALL_ROLES);
            req.getRequestDispatcher("/WEB-INF/views/utilisateurs.jsp").forward(req, resp);
        } catch (ServletException | IOException e) {
            LOG.log(Level.SEVERE, "Affichage impossible", e);
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) {
        try {
            executer(req);
            resp.sendRedirect(req.getRequestURI());
        } catch (IOException e) {
            LOG.log(Level.SEVERE, "Redirection impossible", e);
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        } catch (RuntimeException e) {
            LOG.log(Level.WARNING, "Operation refusee", e);
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        }
    }

    private void executer(HttpServletRequest req) {
        String action = String.valueOf(req.getParameter("action"));
        String auteur = req.getUserPrincipal().getName();
        switch (action) {
            case "creer" -> service.creer(req.getParameter("identifiant"), req.getParameter("prenom"),
                    req.getParameter("nom"), req.getParameter("email"),
                    req.getParameter("motDePasse"), req.getParameter("role"),
                    req.getParameter("affectation"));
            case "role" -> service.changerRole(req.getParameter("id"), req.getParameter("role"), auteur);
            case "activer" -> service.activer(req.getParameter("id"), true, auteur);
            case "desactiver" -> service.activer(req.getParameter("id"), false, auteur);
            default -> throw new IllegalArgumentException("Action inconnue");
        }
    }
}
