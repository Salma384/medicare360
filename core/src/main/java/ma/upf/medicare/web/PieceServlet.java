package ma.upf.medicare.web;

import jakarta.ejb.EJB;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.HttpConstraint;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.ServletSecurity;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;
import java.io.IOException;
import java.nio.file.Files;
import java.util.logging.Level;
import java.util.logging.Logger;
import ma.upf.medicare.piece.PieceException;
import ma.upf.medicare.piece.PieceJointe;
import ma.upf.medicare.piece.PieceService;
import ma.upf.medicare.security.AccesRefuseException;

@WebServlet("/pieces/*")
@ServletSecurity(@HttpConstraint(rolesAllowed = {"MEDECIN", "INFIRMIER"}))
@MultipartConfig(maxFileSize = 10 * 1024 * 1024, maxRequestSize = 11 * 1024 * 1024)
public class PieceServlet extends HttpServlet {
    private static final Logger LOG = Logger.getLogger(PieceServlet.class.getName());

    @EJB
    transient PieceService pieces;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) {
        try {
            Long patientId = patient(req);
            String piece = req.getParameter("piece");
            if (piece == null) {
                req.setAttribute("pieces", pieces.lister(patientId));
                req.getRequestDispatcher("/WEB-INF/views/pieces.jsp").forward(req, resp);
                return;
            }
            PieceJointe p = pieces.trouver(patientId, Long.valueOf(piece));
            resp.setContentType(p.getTypeMime());
            resp.setHeader("Content-Disposition", "attachment; filename=\"piece-" + p.getId()
                    + "." + p.getTypeMime().substring(p.getTypeMime().indexOf('/') + 1) + "\"");
            Files.copy(PieceService.dossier().resolve(p.getNomStocke()), resp.getOutputStream());
        } catch (AccesRefuseException e) {
            erreur(resp, HttpServletResponse.SC_FORBIDDEN);
        } catch (PieceException | NumberFormatException e) {
            erreur(resp, HttpServletResponse.SC_NOT_FOUND);
        } catch (ServletException | IOException e) {
            LOG.log(Level.SEVERE, "Lecture de la pièce impossible", e);
            erreur(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) {
        try {
            Part fichier = req.getPart("fichier");
            pieces.ajouter(patient(req), fichier.getSubmittedFileName(),
                    fichier.getInputStream().readAllBytes());
            resp.sendRedirect(req.getRequestURI());
        } catch (AccesRefuseException e) {
            erreur(resp, HttpServletResponse.SC_FORBIDDEN);
        } catch (PieceException | IllegalStateException | NumberFormatException e) {
            erreur(resp, HttpServletResponse.SC_BAD_REQUEST);
        } catch (ServletException | IOException e) {
            LOG.log(Level.SEVERE, "Envoi de la pièce impossible", e);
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

    private Long patient(HttpServletRequest req) {
        String chemin = req.getPathInfo();
        return Long.valueOf(chemin == null ? "" : chemin.substring(1));
    }
}
