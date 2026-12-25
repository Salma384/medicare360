package ma.upf.medicare.web.filter;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.security.Principal;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;

class LoggingFilterTest {

    @Test
    void logsMetadataWithoutSensitiveQueryOrTokens() throws Exception {
        Logger logger = Logger.getAnonymousLogger();
        logger.setUseParentHandlers(false);
        List<String> messages = new ArrayList<>();
        logger.addHandler(new Handler() {
            @Override
            public void publish(LogRecord record) {
                messages.add(record.getMessage());
            }

            @Override
            public void flush() {
            }

            @Override
            public void close() {
            }
        });

        LoggingFilter filter = new LoggingFilter(logger);
        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpServletResponse resp = mock(HttpServletResponse.class);
        FilterChain chain = mock(FilterChain.class);
        Principal principal = () -> "dr.alami";

        when(req.getMethod()).thenReturn("GET");
        when(req.getRequestURI()).thenReturn("/medicare/home");
        when(req.getQueryString()).thenReturn("token=secret-jwt-123&password=pass");
        when(req.getHeader("Authorization")).thenReturn("Bearer secret-jwt-123");
        when(req.getUserPrincipal()).thenReturn(principal);
        when(resp.getStatus()).thenReturn(200);

        filter.doFilter(req, resp, chain);

        verify(chain).doFilter(req, resp);
        assertTrue(messages.size() == 1);
        String logLine = messages.get(0);
        assertTrue(logLine.contains("GET"));
        assertTrue(logLine.contains("/medicare/home"));
        assertTrue(logLine.contains("200"));
        assertTrue(logLine.contains("dr.alami"));
        assertFalse(logLine.contains("secret-jwt-123"));
        assertFalse(logLine.contains("password"));
        assertFalse(logLine.contains("Bearer"));
    }
}
