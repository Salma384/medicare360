package ma.upf.medicare.web;

import jakarta.inject.Inject;
import jakarta.security.enterprise.identitystore.openid.OpenIdContext;
import jakarta.servlet.annotation.HttpConstraint;
import jakarta.servlet.annotation.ServletSecurity;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

@WebServlet("/logout")
@ServletSecurity(@HttpConstraint(rolesAllowed =
    {"ADMIN", "MEDECIN", "INFIRMIER", "PHARMACIEN", "LABORANTIN", "COMPTABLE", "PATIENT"}))
public class LogoutServlet extends HttpServlet {
    @Inject
    private OpenIdContext openId;

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String idToken = openId.getIdentityToken().getToken();
        String issuer = System.getenv().getOrDefault("OIDC_PUBLIC_ISSUER",
                "http://localhost:8180/realms/medicare");
        req.getSession().invalidate();
        resp.sendRedirect(issuer + "/protocol/openid-connect/logout?id_token_hint=" + idToken);
    }
}
