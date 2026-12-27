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
import ma.upf.medicare.admin.AdministrationService;

@WebServlet("/admin/cliniques")
@ServletSecurity(@HttpConstraint(rolesAllowed = "ADMIN"))
public class CliniqueServlet extends HttpServlet {
    private static final Logger LOG = Logger.getLogger(CliniqueServlet.class.getName());

    @EJB
    transient AdministrationService service;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) {
        try {
            req.setAttribute("cliniques", service.cliniques());
            req.setAttribute("services", service.services());
            req.getRequestDispatcher("/WEB-INF/views/cliniques.jsp").forward(req, resp);
        } catch (ServletException | IOException e) {
            LOG.log(Level.SEVERE, "Affichage impossible", e);
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) {
        try {
            String clinique = req.getParameter("clinique");
            if (clinique == null) {
                service.ajouterClinique(req.getParameter("nom"), req.getParameter("ville"));
            } else {
                service.ajouterService(Long.valueOf(clinique), req.getParameter("nom"));
            }
            resp.sendRedirect(req.getRequestURI());
        } catch (IOException e) {
            LOG.log(Level.SEVERE, "Redirection impossible", e);
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        } catch (RuntimeException e) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        }
    }
}
