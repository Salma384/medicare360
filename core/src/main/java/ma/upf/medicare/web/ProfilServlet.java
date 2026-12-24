package ma.upf.medicare.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.HttpConstraint;
import jakarta.servlet.annotation.ServletSecurity;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.stream.Stream;

@WebServlet("/profil")
@ServletSecurity(@HttpConstraint(rolesAllowed =
    {"ADMIN", "MEDECIN", "INFIRMIER", "PHARMACIEN", "LABORANTIN", "COMPTABLE", "PATIENT"}))
public class ProfilServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setAttribute("utilisateur", req.getUserPrincipal().getName());
        req.setAttribute("roles", Stream.of("ADMIN", "MEDECIN", "INFIRMIER", "PHARMACIEN",
                "LABORANTIN", "COMPTABLE", "PATIENT").filter(req::isUserInRole).toList());
        req.getRequestDispatcher("/WEB-INF/views/profil.jsp").forward(req, resp);
    }
}
