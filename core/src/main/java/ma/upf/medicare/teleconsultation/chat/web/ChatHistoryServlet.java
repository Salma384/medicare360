package ma.upf.medicare.teleconsultation.chat.web;

import jakarta.ejb.EJB;
import jakarta.servlet.annotation.HttpConstraint;
import jakarta.servlet.annotation.ServletSecurity;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.security.Principal;
import ma.upf.medicare.teleconsultation.chat.model.ChatException;
import ma.upf.medicare.teleconsultation.chat.model.ChatException.ErrorCode;
import ma.upf.medicare.teleconsultation.chat.model.ChatHistoryPageDto;
import ma.upf.medicare.teleconsultation.chat.service.ChatJsonMapper;
import ma.upf.medicare.teleconsultation.chat.service.ChatService;

/**
 * Paginated JSON endpoint for loading teleconsultation chat history.
 */
@WebServlet(name = "ChatHistoryServlet", urlPatterns = {"/teleconsultation/chat/historique"})
@ServletSecurity(@HttpConstraint(rolesAllowed = {"MEDECIN", "PATIENT"}))
public class ChatHistoryServlet extends HttpServlet {

    @EJB
    private ChatService chatService;

    public ChatHistoryServlet() {
    }

    ChatHistoryServlet(ChatService chatService) {
        this.chatService = chatService;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json;charset=UTF-8");
        resp.setHeader("Cache-Control", "no-store");

        Principal principal = req.getUserPrincipal();
        if (principal == null || principal.getName() == null || principal.getName().isBlank()) {
            resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            resp.getWriter().write("{\"error\":\"NON_AUTHENTIFIE\"}");
            return;
        }

        String role = req.isUserInRole("MEDECIN") ? "MEDECIN"
                : (req.isUserInRole("PATIENT") ? "PATIENT" : null);
        if (role == null) {
            resp.setStatus(HttpServletResponse.SC_FORBIDDEN);
            resp.getWriter().write("{\"error\":\"NON_AUTORISE\"}");
            return;
        }

        String consultationId = req.getParameter("consultationId");
        int page = parseIntOrDefault(req.getParameter("page"), 0);
        int size = parseIntOrDefault(req.getParameter("size"), ChatService.DEFAULT_PAGE_SIZE);

        try {
            ChatHistoryPageDto history = chatService.getHistory(principal.getName(), role, consultationId, page, size);
            resp.setStatus(HttpServletResponse.SC_OK);
            resp.getWriter().write(ChatJsonMapper.toHistoryJson(history));
        } catch (ChatException ex) {
            int status = ex.getErrorCode() == ErrorCode.NON_AUTHENTIFIE
                    ? HttpServletResponse.SC_UNAUTHORIZED
                    : HttpServletResponse.SC_FORBIDDEN;
            resp.setStatus(status);
            resp.getWriter().write("{\"error\":\"" + ChatJsonMapper.escapeJson(ex.getErrorCode().name()) + "\"}");
        }
    }

    private static int parseIntOrDefault(String raw, int defaultVal) {
        if (raw == null || raw.isBlank()) {
            return defaultVal;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException ex) {
            return defaultVal;
        }
    }
}
