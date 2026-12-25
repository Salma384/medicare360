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
 * JSON polling endpoint used by the patient's browser to refresh queue position,
 * estimated waiting time, and teleconsultation status without exposing other patients' data.
 */
@WebServlet(name = "WaitingRoomStatusServlet", urlPatterns = {"/teleconsultation/attente/statut"})
@ServletSecurity(@HttpConstraint(rolesAllowed = {"PATIENT"}))
public class WaitingRoomStatusServlet extends HttpServlet {

    @EJB
    private WaitingRoomService waitingRoomService;

    public WaitingRoomStatusServlet() {
    }

    WaitingRoomStatusServlet(WaitingRoomService waitingRoomService) {
        this.waitingRoomService = waitingRoomService;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json;charset=UTF-8");
        resp.setHeader("Cache-Control", "no-store");

        Principal principal = req.getUserPrincipal();
        if (principal == null || principal.getName() == null || principal.getName().isBlank()) {
            resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            resp.getWriter().write("{\"error\":\"UNAUTHORIZED\"}");
            return;
        }

        String rdvId = req.getParameter("rdvId");
        if (rdvId == null || rdvId.isBlank()) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            resp.getWriter().write("{\"error\":\"MISSING_RDV_ID\"}");
            return;
        }

        try {
            PositionAttenteDto dto = waitingRoomService.consulterPosition(principal.getName(), rdvId.trim());
            resp.setStatus(HttpServletResponse.SC_OK);
            resp.getWriter().write(toJson(dto));
        } catch (WaitingRoomException ex) {
            int status = switch (ex.getErrorCode()) {
                case NON_AUTORISE -> HttpServletResponse.SC_FORBIDDEN;
                case ABSENT_DE_FILE, RENDEZ_VOUS_INTROUVABLE -> HttpServletResponse.SC_NOT_FOUND;
                default -> HttpServletResponse.SC_BAD_REQUEST;
            };
            resp.setStatus(status);
            resp.getWriter().write("{\"error\":\"" + escapeJson(ex.getErrorCode().name()) + "\"}");
        }
    }

    private static String toJson(PositionAttenteDto dto) {
        return "{"
                + "\"rendezVousId\":\"" + escapeJson(dto.rendezVousId()) + "\","
                + "\"medecinNom\":\"" + escapeJson(dto.medecinNom()) + "\","
                + "\"specialite\":\"" + escapeJson(dto.specialite()) + "\","
                + "\"statut\":\"" + escapeJson(dto.statut().name()) + "\","
                + "\"position\":" + dto.position() + ","
                + "\"patientsDevant\":" + dto.patientsDevant() + ","
                + "\"tailleFile\":" + dto.tailleFile() + ","
                + "\"tempsAttenteEstimeMinutes\":" + dto.tempsAttenteEstimeMinutes() + ","
                + "\"derniereMiseAJour\":\"" + escapeJson(dto.derniereMiseAJour().toString()) + "\""
                + "}";
    }

    private static String escapeJson(String value) {
        if (value == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        return sb.toString();
    }
}
