package ma.upf.medicare.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

@WebFilter("/*")
public class RequeteRestaureeFilter extends HttpFilter {
    @Override
    protected void doFilter(HttpServletRequest req, HttpServletResponse resp, FilterChain chain)
            throws IOException, ServletException {
        if ("GET".equals(req.getMethod()) && parametresAbsents(req)) {
            String query = req.getQueryString();
            resp.sendRedirect(req.getRequestURI() + (query == null ? "" : "?" + query));
            return;
        }
        chain.doFilter(req, resp);
    }

    private boolean parametresAbsents(HttpServletRequest req) {
        try {
            req.getParameter("page");
            return false;
        } catch (NullPointerException e) {
            return true;
        }
    }
}
