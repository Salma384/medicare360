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
import ma.upf.medicare.dossier.DossierService;
import ma.upf.medicare.security.AccesRefuseException;
import ma.upf.medicare.security.DelegationService;

@WebServlet("/dossiers/*")
@ServletSecurity(@HttpConstraint(rolesAllowed = {"MEDECIN", "INFIRMIER"}))
public class DossierServlet extends HttpServlet {
    @EJB
    private DossierService dossiers;
    @EJB
    private DelegationService delegations;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        try {
            req.setAttribute("dossier", dossiers.consulter(identifiant(req)));
            req.getRequestDispatcher("/WEB-INF/views/dossier-acces.jsp").forward(req, resp);
        } catch (AccesRefuseException e) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN);
        } catch (NumberFormatException e) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            delegations.deleguer(identifiant(req), req.getParameter("confrere"),
                    Integer.parseInt(req.getParameter("jours")));
            resp.sendRedirect(req.getRequestURI());
        } catch (AccesRefuseException e) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN);
        } catch (RuntimeException e) {
            resp.sendError(HttpServletResponse.SC_BAD_REQUEST);
        }
    }

    private Long identifiant(HttpServletRequest req) {
        String chemin = req.getPathInfo();
        return Long.valueOf(chemin == null ? "" : chemin.substring(1));
    }
}
