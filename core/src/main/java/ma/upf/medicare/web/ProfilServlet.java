package ma.upf.medicare.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.HttpConstraint;
import jakarta.servlet.annotation.ServletSecurity;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import ma.upf.medicare.web.model.NavigationMenuBuilder;

@WebServlet("/profil")
@ServletSecurity(@HttpConstraint(rolesAllowed =
    {"ADMIN", "MEDECIN", "INFIRMIER", "PHARMACIEN", "LABORANTIN", "COMPTABLE", "PATIENT"}))
public class ProfilServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setAttribute("utilisateur", req.getUserPrincipal().getName());
        var roles = NavigationMenuBuilder.resolveUserRoles(req);
        req.setAttribute("roles", roles);
        req.setAttribute("principalName", req.getUserPrincipal().getName());
        req.setAttribute("primaryRole", roles.getFirst());
        req.setAttribute("menuItems", NavigationMenuBuilder.buildMenu(roles));
        if ("en".equals(req.getParameter("lang")) || "fr".equals(req.getParameter("lang")))
            req.getSession().setAttribute("medicareLocale", java.util.Locale.forLanguageTag(req.getParameter("lang")));
        var locale = req.getSession().getAttribute("medicareLocale");
        req.setAttribute("currentLocale", locale instanceof java.util.Locale saved ? saved.getLanguage() : "fr");
        req.getRequestDispatcher("/WEB-INF/views/profil.jsp").forward(req, resp);
    }
}
