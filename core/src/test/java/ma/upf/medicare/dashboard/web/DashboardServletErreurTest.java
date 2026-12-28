package ma.upf.medicare.dashboard.web;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import ma.upf.medicare.dashboard.service.DashboardCacheService;
import org.junit.jupiter.api.Test;

class DashboardServletErreurTest {

    private final DashboardServlet servlet = new DashboardServlet(mock(DashboardCacheService.class));
    private final HttpServletRequest req = mock(HttpServletRequest.class);
    private final HttpServletResponse resp = mock(HttpServletResponse.class);

    @Test
    void repond500QuandLEcritureEchoue() throws Exception {
        doThrow(new IOException("coupure")).when(resp).sendError(HttpServletResponse.SC_UNAUTHORIZED);

        servlet.doGet(req, resp);

        verify(resp).setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
    }

    @Test
    void neModifiePasUneReponseDejaEnvoyee() throws Exception {
        doThrow(new IOException("coupure")).when(resp).sendError(HttpServletResponse.SC_UNAUTHORIZED);
        when(resp.isCommitted()).thenReturn(true);

        servlet.doGet(req, resp);

        verify(resp, never()).setStatus(anyInt());
    }
}
