package ma.upf.medicare.web;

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
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        var roles = Stream.of("ADMIN", "MEDECIN", "INFIRMIER", "PHARMACIEN",
                "LABORANTIN", "COMPTABLE", "PATIENT").filter(req::isUserInRole).toList();
        resp.setContentType("text/plain;charset=UTF-8");
        resp.getWriter().println("Utilisateur : " + req.getUserPrincipal().getName());
        resp.getWriter().println("Rôles : " + roles);
    }
}
