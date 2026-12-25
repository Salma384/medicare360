package ma.upf.medicare.web.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.security.Principal;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Logs HTTP request metadata (method, URI path, status, duration, principal)
 * without ever recording tokens, passwords, query parameters, headers, or medical content.
 */
@WebFilter("/*")
public class LoggingFilter extends HttpFilter {

    private static final Logger DEFAULT_LOGGER = Logger.getLogger(LoggingFilter.class.getName());
    private final Logger logger;

    public LoggingFilter() {
        this(DEFAULT_LOGGER);
    }

    LoggingFilter(Logger logger) {
        this.logger = logger;
    }

    @Override
    protected void doFilter(HttpServletRequest req, HttpServletResponse resp, FilterChain chain)
            throws IOException, ServletException {
        long startNanos = System.nanoTime();
        try {
            chain.doFilter(req, resp);
        } finally {
            long durationMs = (System.nanoTime() - startNanos) / 1_000_000L;
            String method = sanitizeLogValue(req.getMethod());
            // Use getRequestURI() only (never getQueryString()) so tokens/codes/params are never logged.
            String path = sanitizeLogValue(req.getRequestURI());
            Principal principal = req.getUserPrincipal();
            String user = principal != null ? sanitizeLogValue(principal.getName()) : "anonymous";
            int status = resp.getStatus();

            logger.log(Level.INFO, () -> String.format(
                    "HTTP %s %s -> %d (%d ms) [user=%s]",
                    method, path, status, durationMs, user));
        }
    }

    private static String sanitizeLogValue(String value) {
        if (value == null) {
            return "-";
        }
        // Prevent log injection (CRLF) while keeping the path/identifier readable.
        return value.replace('\r', '_').replace('\n', '_');
    }
}
