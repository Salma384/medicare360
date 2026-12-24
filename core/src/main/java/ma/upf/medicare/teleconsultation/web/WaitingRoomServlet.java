package ma.upf.medicare.teleconsultation.web;

import jakarta.ejb.EJB;
import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.HttpConstraint;
import jakarta.servlet.annotation.ServletSecurity;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.Principal;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import ma.upf.medicare.teleconsultation.model.PositionAttenteDto;
import ma.upf.medicare.teleconsultation.model.TeleconsultationAutorisationDto;
import ma.upf.medicare.teleconsultation.model.WaitingRoomException;
import ma.upf.medicare.teleconsultation.model.WaitingRoomException.ErrorCode;
import ma.upf.medicare.teleconsultation.service.WaitingRoomService;
import ma.upf.medicare.teleconsultation.spi.TeleconsultationAppointmentProvider;

/**
 * MVC controller for the F-28 virtual waiting room page.
 * Restricted server-side to authenticated users with the PATIENT role.
 */
@WebServlet(name = "WaitingRoomServlet", urlPatterns = {"/teleconsultation/attente"})
@ServletSecurity(@HttpConstraint(rolesAllowed = {"PATIENT"}))
public class WaitingRoomServlet extends HttpServlet {

    static final String VIEW_PATH = "/WEB-INF/views/teleconsultation/waiting-room.jsp";
    static final String SESSION_LOCALE_ATTR = "medicareLocale";
    static final String SESSION_FLASH_ATTR = "waitingRoomFlashKey";
    static final String SESSION_ERROR_ATTR = "waitingRoomErrorKey";

    @EJB
    private WaitingRoomService waitingRoomService;

    @Inject
    private TeleconsultationAppointmentProvider appointmentProvider;

    public WaitingRoomServlet() {
    }

    WaitingRoomServlet(
            WaitingRoomService waitingRoomService,
            TeleconsultationAppointmentProvider appointmentProvider) {
        this.waitingRoomService = waitingRoomService;
        this.appointmentProvider = appointmentProvider;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        Principal principal = req.getUserPrincipal();
        if (principal == null || principal.getName() == null || principal.getName().isBlank()) {
            resp.sendError(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }
        String patientId = principal.getName();
        Locale locale = resolveLocale(req);
        req.setAttribute("currentLocale", locale.getLanguage());
        req.setAttribute("patientId", patientId);

        consumeFlash(req);

        List<TeleconsultationAutorisationDto> upcoming = appointmentProvider.findUpcomingForPatient(patientId);
        req.setAttribute("upcomingAppointments", upcoming);

        String rdvId = trimToNull(req.getParameter("rdvId"));
        if (rdvId == null && upcoming.size() == 1) {
            rdvId = upcoming.get(0).rendezVousId();
        }
        req.setAttribute("selectedRdvId", rdvId);

        if (rdvId != null) {
            loadWaitingRoomState(req, resp, patientId, rdvId);
            if (resp.isCommitted()) {
                return;
            }
        }

        req.getRequestDispatcher(VIEW_PATH).forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        Principal principal = req.getUserPrincipal();
        if (principal == null || principal.getName() == null || principal.getName().isBlank()) {
            resp.sendError(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }
        String patientId = principal.getName();
        String action = trimToNull(req.getParameter("action"));
        String rdvId = trimToNull(req.getParameter("rdvId"));
        HttpSession session = req.getSession(true);

        try {
            if ("join".equals(action)) {
                waitingRoomService.rejoindreFile(patientId, rdvId);
                session.setAttribute(SESSION_FLASH_ATTR, "waiting.msg.joined");
            } else if ("leave".equals(action)) {
                waitingRoomService.quitterFile(patientId, rdvId);
                session.setAttribute(SESSION_FLASH_ATTR, "waiting.msg.left");
            } else if ("cancel".equals(action)) {
                waitingRoomService.annulerTeleconsultation(patientId, rdvId);
                session.setAttribute(SESSION_FLASH_ATTR, "waiting.msg.cancelled");
            } else {
                session.setAttribute(SESSION_ERROR_ATTR, "waiting.error.invalid_action");
            }
        } catch (WaitingRoomException ex) {
            session.setAttribute(SESSION_ERROR_ATTR, mapErrorKey(ex.getErrorCode()));
        }

        StringBuilder redirect = new StringBuilder(req.getContextPath()).append("/teleconsultation/attente");
        if (rdvId != null) {
            redirect.append("?rdvId=").append(URLEncoder.encode(rdvId, StandardCharsets.UTF_8));
        }
        resp.sendRedirect(redirect.toString());
    }

    private void loadWaitingRoomState(
            HttpServletRequest req,
            HttpServletResponse resp,
            String patientId,
            String rdvId) throws IOException {
        try {
            PositionAttenteDto position = waitingRoomService.consulterPosition(patientId, rdvId);
            req.setAttribute("positionInfo", position);
        } catch (WaitingRoomException ex) {
            if (ex.getErrorCode() == ErrorCode.NON_AUTORISE) {
                resp.sendError(HttpServletResponse.SC_FORBIDDEN, "Accès refusé à cette file d'attente");
                return;
            }
            if (ex.getErrorCode() == ErrorCode.ABSENT_DE_FILE) {
                Optional<TeleconsultationAutorisationDto> auth = appointmentProvider
                        .findAuthorizedAppointment(rdvId, patientId);
                if (auth.isPresent()) {
                    req.setAttribute("authorizedAppointment", auth.get());
                } else {
                    req.setAttribute("errorKey", "waiting.error.not_found");
                }
            } else {
                req.setAttribute("errorKey", mapErrorKey(ex.getErrorCode()));
            }
        }
    }

    private static void consumeFlash(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        if (session == null) {
            return;
        }
        Object flash = session.getAttribute(SESSION_FLASH_ATTR);
        if (flash != null) {
            req.setAttribute("flashKey", flash);
            session.removeAttribute(SESSION_FLASH_ATTR);
        }
        Object error = session.getAttribute(SESSION_ERROR_ATTR);
        if (error != null) {
            req.setAttribute("errorKey", error);
            session.removeAttribute(SESSION_ERROR_ATTR);
        }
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

    private static String mapErrorKey(ErrorCode code) {
        return switch (code) {
            case NON_AUTORISE -> "waiting.error.unauthorized";
            case RENDEZ_VOUS_INTROUVABLE -> "waiting.error.not_found";
            case STATUT_INVALIDE -> "waiting.error.invalid_status";
            case DEJA_DANS_FILE -> "waiting.error.already_joined";
            case ABSENT_DE_FILE -> "waiting.error.not_in_queue";
        };
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
