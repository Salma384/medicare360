package ma.upf.medicare.dashboard.web;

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
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;
import ma.upf.medicare.dashboard.model.DashboardPeriod;
import ma.upf.medicare.dashboard.model.DashboardSnapshotDto;
import ma.upf.medicare.dashboard.service.DashboardCacheService;
import ma.upf.medicare.web.model.NavigationMenuBuilder;

/**
 * MVC controller for the F-30 executive & departmental dashboard.
 * Restricted server-side to ADMIN, MEDECIN, COMPTABLE, and PHARMACIEN roles.
 */
@WebServlet(name = "DashboardServlet", urlPatterns = {"/dashboard", "/dashboard/data"})
@ServletSecurity(@HttpConstraint(rolesAllowed = {"ADMIN", "MEDECIN", "COMPTABLE", "PHARMACIEN"}))
public class DashboardServlet extends HttpServlet {

    private static final Logger LOG = Logger.getLogger(DashboardServlet.class.getName());
    static final String VIEW_PATH = "/WEB-INF/views/dashboard/dashboard.jsp";
    static final String SESSION_LOCALE_ATTR = "medicareLocale";

    @EJB
    private DashboardCacheService dashboardCacheService;

    public DashboardServlet() {
    }

    DashboardServlet(DashboardCacheService dashboardCacheService) {
        this.dashboardCacheService = dashboardCacheService;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) {
        try {
            traiter(req, resp);
        } catch (IOException | ServletException e) {
            LOG.log(Level.SEVERE, "Erreur du tableau de bord", e);
            if (!resp.isCommitted()) {
                resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            }
        }
    }

    private void traiter(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        Principal principal = req.getUserPrincipal();
        if (principal == null || principal.getName() == null || principal.getName().isBlank()) {
            resp.sendError(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }

        List<String> roles = NavigationMenuBuilder.resolveUserRoles(req);
        boolean authorized = roles.stream().anyMatch(
                r -> "ADMIN".equals(r) || "MEDECIN".equals(r) || "COMPTABLE".equals(r) || "PHARMACIEN".equals(r));
        if (!authorized) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN, "Accès refusé au tableau de bord");
            return;
        }

        Locale locale = resolveLocale(req);
        boolean forceRefresh = "true".equalsIgnoreCase(req.getParameter("refresh"));
        resp.setHeader("Cache-Control", "private, no-store");
        DashboardPeriod period;
        String format;
        try {
            format = DashboardFilters.value(req, "export");
            if (format != null && !Set.of("pdf","xlsx").contains(format)) throw new IllegalArgumentException();
            period = DashboardFilters.parse(req, roles.contains("MEDECIN") && !roles.contains("ADMIN")
                    ? principal.getName() : null);
        } catch (IllegalArgumentException | java.time.DateTimeException invalid) {
            resp.sendError(400);
            return;
        }
        DashboardSnapshotDto snapshot = dashboardCacheService.getDashboard(period, forceRefresh, Set.copyOf(roles));

        if (format != null) {
            byte[] bytes;
            try {
                bytes = DashboardReport.render(snapshot, locale, format);
            } catch (IOException | RuntimeException failure) {
                resp.sendError(500);
                return;
            }
            resp.setContentType(format.equals("pdf") ? "application/pdf"
                    : "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            resp.setHeader("Content-Disposition", "attachment; filename=medicare-" + period.endDate() + "." + format);
            resp.setContentLength(bytes.length);
            resp.getOutputStream().write(bytes);
            return;
        }
        if ("/dashboard/data".equals(req.getServletPath())) {
            resp.setContentType("application/json;charset=UTF-8");
            try (var json = jakarta.json.bind.JsonbBuilder.create()) {
                json.toJson(DashboardData.of(snapshot), resp.getWriter());
            } catch (Exception failure) {
                throw new ServletException(failure);
            }
            return;
        }

        req.setAttribute("currentLocale", locale.getLanguage());
        req.setAttribute("principalName", principal.getName());
        req.setAttribute("primaryRole", roles.isEmpty() ? "ADMIN" : roles.get(0));
        req.setAttribute("menuItems", NavigationMenuBuilder.buildMenu(roles));
        req.setAttribute("snapshot", snapshot);
        if (snapshot != null && snapshot.generatedAt() != null)
            req.setAttribute("generated", java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm 'UTC'")
                    .withZone(java.time.ZoneOffset.UTC).format(snapshot.generatedAt()));
        req.setAttribute("cacheTtlSeconds", dashboardCacheService.getTtl().toSeconds());

        req.getRequestDispatcher(VIEW_PATH).forward(req, resp);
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
}
