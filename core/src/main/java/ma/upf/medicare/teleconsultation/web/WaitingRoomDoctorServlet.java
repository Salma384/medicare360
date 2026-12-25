package ma.upf.medicare.teleconsultation.web;

import jakarta.ejb.EJB;
import jakarta.servlet.annotation.HttpConstraint;
import jakarta.servlet.annotation.ServletSecurity;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.security.Principal;
import ma.upf.medicare.teleconsultation.model.PositionAttenteDto;
import ma.upf.medicare.teleconsultation.model.WaitingRoomException;
import ma.upf.medicare.teleconsultation.model.WaitingRoomException.ErrorCode;
import ma.upf.medicare.teleconsultation.service.WaitingRoomService;

/**
 * Server-side protected endpoint allowing an authenticated physician (MEDECIN)
 * to advance their own teleconsultation queue states (ready, start, complete, cancel).
 * Protected against CSRF by {@code CsrfFilter} on POST requests.
 */
@WebServlet(name = "WaitingRoomDoctorServlet", urlPatterns = {"/teleconsultation/medecin/file"})
@ServletSecurity(@HttpConstraint(rolesAllowed = {"MEDECIN"}))
public class WaitingRoomDoctorServlet extends HttpServlet {

    @EJB
    private WaitingRoomService waitingRoomService;

    public WaitingRoomDoctorServlet() {
    }

    WaitingRoomDoctorServlet(WaitingRoomService waitingRoomService) {
        this.waitingRoomService = waitingRoomService;
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json;charset=UTF-8");
        resp.setHeader("Cache-Control", "no-store");

        Principal principal = req.getUserPrincipal();
        if (principal == null || principal.getName() == null || principal.getName().isBlank()) {
            resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            resp.getWriter().write("{\"error\":\"UNAUTHORIZED\"}");
            return;
        }

        String medecinId = principal.getName();
        String action = req.getParameter("action");
        String rdvId = req.getParameter("rdvId");
        if (action == null || action.isBlank() || rdvId == null || rdvId.isBlank()) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            resp.getWriter().write("{\"error\":\"MISSING_PARAMETERS\"}");
            return;
        }

        try {
            PositionAttenteDto updated = switch (action.trim()) {
                case "ready" -> waitingRoomService.marquerMedecinPret(medecinId, rdvId.trim());
                case "start" -> waitingRoomService.demarrerConsultation(medecinId, rdvId.trim());
                case "complete" -> waitingRoomService.terminerConsultation(medecinId, rdvId.trim());
                case "cancel" -> waitingRoomService.annulerParMedecin(medecinId, rdvId.trim());
                default -> throw new WaitingRoomException(ErrorCode.STATUT_INVALIDE, "Action inconnue");
            };
            resp.setStatus(HttpServletResponse.SC_OK);
            resp.getWriter().write("{\"rendezVousId\":\"" + updated.rendezVousId()
                    + "\",\"statut\":\"" + updated.statut().name()
                    + "\",\"chatUrl\":\"" + req.getContextPath()
                    + "/teleconsultation/chat?consultationId=" + updated.rendezVousId() + "\"}");
        } catch (WaitingRoomException ex) {
            int status = switch (ex.getErrorCode()) {
                case NON_AUTORISE -> HttpServletResponse.SC_FORBIDDEN;
                case ABSENT_DE_FILE, RENDEZ_VOUS_INTROUVABLE -> HttpServletResponse.SC_NOT_FOUND;
                default -> HttpServletResponse.SC_BAD_REQUEST;
            };
            resp.setStatus(status);
            resp.getWriter().write("{\"error\":\"" + ex.getErrorCode().name() + "\"}");
        }
    }
}
