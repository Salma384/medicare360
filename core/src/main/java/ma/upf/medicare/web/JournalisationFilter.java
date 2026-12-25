package ma.upf.medicare.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import org.jboss.logging.Logger;
import org.jboss.logging.MDC;

@WebFilter("/*")
public class JournalisationFilter extends HttpFilter {
    private static final Logger LOG = Logger.getLogger(JournalisationFilter.class);
    private static final String ENTETE = "X-Correlation-ID";

    @Override
    protected void doFilter(HttpServletRequest req, HttpServletResponse resp, FilterChain chain)
            throws IOException, ServletException {
        String id = req.getHeader(ENTETE);
        if (id == null || !id.matches("[A-Za-z0-9-]{1,64}")) {
            id = UUID.randomUUID().toString();
        }
        resp.setHeader(ENTETE, id);
        MDC.put("correlationId", id);
        long debut = System.currentTimeMillis();
        try {
            chain.doFilter(req, resp);
        } finally {
            if (!"/health".equals(req.getServletPath())) {
                LOG.infof("%s %s -> %d (%d ms)", req.getMethod(), req.getRequestURI(),
                        resp.getStatus(), System.currentTimeMillis() - debut);
            }
            MDC.remove("correlationId");
        }
    }
}
