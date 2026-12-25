package ma.upf.medicare.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;

@WebFilter("/*")
public class CsrfFilter extends HttpFilter {
    @Override
    protected void doFilter(HttpServletRequest req, HttpServletResponse resp, FilterChain chain)
            throws IOException, ServletException {
        String chemin = req.getServletPath();
        if (chemin.equals("/health") || chemin.startsWith("/api/")) {
            chain.doFilter(req, resp);
            return;
        }
        var session = req.getSession();
        String jeton = (String) session.getAttribute("csrfToken");
        if (jeton == null) {
            jeton = UUID.randomUUID().toString();
            session.setAttribute("csrfToken", jeton);
        }
        if ("POST".equals(req.getMethod())) {
            req.setCharacterEncoding("UTF-8");
            if (!jeton.equals(req.getParameter("_csrf"))) {
                resp.sendError(HttpServletResponse.SC_FORBIDDEN, "Jeton CSRF invalide");
                return;
            }
        }
        chain.doFilter(req, resp);
    }
}
