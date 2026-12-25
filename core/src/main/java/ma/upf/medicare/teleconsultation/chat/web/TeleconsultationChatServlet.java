package ma.upf.medicare.teleconsultation.chat.web;

import jakarta.ejb.EJB;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.HttpConstraint;
import jakarta.servlet.annotation.ServletSecurity;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.security.Principal;
import java.util.Locale;
import ma.upf.medicare.teleconsultation.chat.model.ChatException;
import ma.upf.medicare.teleconsultation.chat.model.ChatException.ErrorCode;
import ma.upf.medicare.teleconsultation.chat.model.ChatHistoryPageDto;
import ma.upf.medicare.teleconsultation.chat.model.TeleconsultationSessionDto;
import ma.upf.medicare.teleconsultation.chat.service.ChatService;
import ma.upf.medicare.web.model.NavigationMenuBuilder;

/**
 * MVC controller for the F-29 teleconsultation chat view.
 * Restricted server-side to MEDECIN and PATIENT roles.
 */
@WebServlet(name = "TeleconsultationChatServlet", urlPatterns = {"/teleconsultation/chat"})
@ServletSecurity(@HttpConstraint(rolesAllowed = {"MEDECIN", "PATIENT"}))
public class TeleconsultationChatServlet extends HttpServlet {

    static final String VIEW_PATH = "/WEB-INF/views/teleconsultation/chat.jsp";
    static final String SESSION_LOCALE_ATTR = "medicareLocale";

    @EJB
    private ChatService chatService;

    public TeleconsultationChatServlet() {
    }

    TeleconsultationChatServlet(ChatService chatService) {
        this.chatService = chatService;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        Principal principal = req.getUserPrincipal();
        if (principal == null || principal.getName() == null || principal.getName().isBlank()) {
            resp.sendError(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }

        String userId = principal.getName();
        String userRole = resolveChatRole(req);
        if (userRole == null) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN, "Rôle non autorisé");
            return;
        }

        Locale locale = resolveLocale(req);
        req.setAttribute("currentLocale", locale.getLanguage());
        req.setAttribute("userId", userId);
        req.setAttribute("userRole", userRole);
        req.setAttribute("principalName", userId);
        req.setAttribute("primaryRole", userRole);
        req.setAttribute("menuItems", NavigationMenuBuilder.buildMenu(NavigationMenuBuilder.resolveUserRoles(req)));

        String consultationId = trimToNull(req.getParameter("consultationId"));
        if (consultationId == null) {
            req.setAttribute("errorKey", "chat.error.missing_consultation");
            req.getRequestDispatcher(VIEW_PATH).forward(req, resp);
            return;
        }

        try {
            TeleconsultationSessionDto sessionDto = chatService
                    .requireAuthorizedSession(consultationId, userId, userRole);
            ChatHistoryPageDto history = chatService
                    .getHistory(userId, userRole, consultationId, 0, ChatService.DEFAULT_PAGE_SIZE);

            req.setAttribute("chatSession", sessionDto);
            req.setAttribute("interlocutorName", sessionDto.resolveInterlocutorName(userRole));
            req.setAttribute("historyPage", history);
            req.getRequestDispatcher(VIEW_PATH).forward(req, resp);
        } catch (ChatException ex) {
            if (ex.getErrorCode() == ErrorCode.NON_AUTORISE) {
                resp.sendError(HttpServletResponse.SC_FORBIDDEN, "Accès refusé à cette conversation");
                return;
            }
            req.setAttribute("errorKey", "chat.error.inactive");
            req.getRequestDispatcher(VIEW_PATH).forward(req, resp);
        }
    }

    private static String resolveChatRole(HttpServletRequest req) {
        if (req.isUserInRole("MEDECIN")) {
            return "MEDECIN";
        }
        if (req.isUserInRole("PATIENT")) {
            return "PATIENT";
        }
        return null;
    }

    private static Locale resolveLocale(HttpServletRequest req) {
        String langParam = req.getParameter("lang");
        HttpSession session = req.getSession(false);
        if ("en".equalsIgnoreCase(langParam) || "fr".equalsIgnoreCase(langParam)) {
            Locale chosen = Locale.forLanguageTag(langParam.toLowerCase(Locale.ROOT));
            req.getSession(true).setAttribute(SESSION_LOCALE_ATTR, chosen);
            return chosen;
        }
        if (session != null && session.getAttribute(SESSION_LOCALE_ATTR) instanceof Locale saved) {
            return saved;
        }
        Locale reqLocale = req.getLocale();
        if (reqLocale != null && "en".equalsIgnoreCase(reqLocale.getLanguage())) {
            return Locale.ENGLISH;
        }
        return Locale.FRENCH;
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
