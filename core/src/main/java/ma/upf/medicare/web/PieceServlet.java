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
import ma.upf.medicare.piece.PieceException;
import ma.upf.medicare.piece.PieceJointe;
import ma.upf.medicare.piece.PieceService;
import ma.upf.medicare.security.AccesRefuseException;

@WebServlet("/pieces/*")
@ServletSecurity(@HttpConstraint(rolesAllowed = {"MEDECIN", "INFIRMIER"}))
@MultipartConfig(maxFileSize = 10 * 1024 * 1024, maxRequestSize = 11 * 1024 * 1024)
public class PieceServlet extends HttpServlet {
    @EJB
    transient PieceService pieces;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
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
            resp.sendError(HttpServletResponse.SC_FORBIDDEN);
        } catch (PieceException | NumberFormatException e) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        try {
            Part fichier = req.getPart("fichier");
            pieces.ajouter(patient(req), fichier.getSubmittedFileName(),
                    fichier.getInputStream().readAllBytes());
            resp.sendRedirect(req.getRequestURI());
        } catch (AccesRefuseException e) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN);
        } catch (PieceException | IllegalStateException | NumberFormatException e) {
            resp.sendError(HttpServletResponse.SC_BAD_REQUEST);
        }
    }

    private Long patient(HttpServletRequest req) {
        String chemin = req.getPathInfo();
        return Long.valueOf(chemin == null ? "" : chemin.substring(1));
    }
}
