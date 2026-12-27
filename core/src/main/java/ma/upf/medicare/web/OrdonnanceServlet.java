package ma.upf.medicare.web;

import jakarta.ejb.EJB;
import jakarta.servlet.annotation.HttpConstraint;
import jakarta.servlet.annotation.ServletSecurity;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;
import ma.upf.medicare.consultation.ConsultationException;
import ma.upf.medicare.consultation.OrdonnancePdfService;
import ma.upf.medicare.security.AccesRefuseException;

@WebServlet("/ordonnances/*")
@ServletSecurity(@HttpConstraint(rolesAllowed = {"MEDECIN"}))
public class OrdonnanceServlet extends HttpServlet {
    private static final Logger LOG = Logger.getLogger(OrdonnanceServlet.class.getName());

    @EJB
    transient OrdonnancePdfService service;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) {
        try {
            String chemin = req.getPathInfo();
            Long id = Long.valueOf(chemin == null ? "" : chemin.substring(1));
            byte[] pdf = service.generer(id);
            resp.setContentType("application/pdf");
            resp.setHeader("Content-Disposition", "attachment; filename=\"ordonnance-" + id + ".pdf\"");
            resp.getOutputStream().write(pdf);
        } catch (AccesRefuseException e) {
            erreur(resp, HttpServletResponse.SC_FORBIDDEN);
        } catch (ConsultationException | NumberFormatException e) {
            erreur(resp, HttpServletResponse.SC_NOT_FOUND);
        } catch (IOException e) {
            LOG.log(Level.SEVERE, "Affichage impossible", e);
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
