package ma.upf.medicare.web;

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
import java.util.List;
import java.util.Locale;
import ma.upf.medicare.web.model.MenuItem;
import ma.upf.medicare.web.model.NavigationMenuBuilder;

/**
 * Front controller for the MediCare 360 home dashboard.
 * Protected server-side for all 7 Keycloak hospital roles.
 */
@WebServlet(name = "HomeServlet", urlPatterns = {"", "/home"})
@ServletSecurity(@HttpConstraint(rolesAllowed = {
    "ADMIN", "MEDECIN", "INFIRMIER", "PHARMACIEN", "LABORANTIN", "COMPTABLE", "PATIENT"
}))
public class HomeServlet extends HttpServlet {

    static final String HOME_VIEW = "/WEB-INF/views/home.jsp";
    static final String SESSION_LOCALE_ATTR = "medicareLocale";

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        Locale locale = resolveLocale(req);
        List<String> userRoles = NavigationMenuBuilder.resolveUserRoles(req);
        List<MenuItem> menuItems = NavigationMenuBuilder.buildMenu(userRoles);

        Principal principal = req.getUserPrincipal();
        String principalName = principal != null ? principal.getName() : "";
        String primaryRole = userRoles.isEmpty() ? "USER" : userRoles.get(0);

        req.setAttribute("currentLocale", locale.getLanguage());
        req.setAttribute("principalName", principalName);
        req.setAttribute("userRoles", userRoles);
        req.setAttribute("primaryRole", primaryRole);
        req.setAttribute("menuItems", menuItems);

        req.getRequestDispatcher(HOME_VIEW).forward(req, resp);
    }

    private Locale resolveLocale(HttpServletRequest req) {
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
