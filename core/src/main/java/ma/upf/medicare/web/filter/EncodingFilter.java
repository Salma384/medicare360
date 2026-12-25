package ma.upf.medicare.web.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Forces UTF-8 character encoding on all HTTP requests and responses.
 */
@WebFilter("/*")
public class EncodingFilter extends HttpFilter {

    private static final String UTF_8 = StandardCharsets.UTF_8.name();

    @Override
    protected void doFilter(HttpServletRequest req, HttpServletResponse resp, FilterChain chain)
            throws IOException, ServletException {
        if (req.getCharacterEncoding() == null) {
            req.setCharacterEncoding(UTF_8);
        }
        resp.setCharacterEncoding(UTF_8);
        chain.doFilter(req, resp);
    }
}
