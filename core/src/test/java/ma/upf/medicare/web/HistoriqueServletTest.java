package ma.upf.medicare.web;

import static org.mockito.Mockito.*;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import ma.upf.medicare.consultation.ConsultationException;
import ma.upf.medicare.consultation.HistoriqueService;
import ma.upf.medicare.consultation.OrdonnancePdfService;
import ma.upf.medicare.security.AccesRefuseException;
import org.junit.jupiter.api.Test;

class HistoriqueServletTest {
    private final HttpServletRequest req = mock(HttpServletRequest.class);
    private final HttpServletResponse resp = mock(HttpServletResponse.class);

    @Test
    void afficheLHistoriqueEtGereLesErreurs() throws ServletException, IOException {
        HistoriqueServlet servlet = new HistoriqueServlet();
        servlet.service = mock(HistoriqueService.class);
        RequestDispatcher vue = mock(RequestDispatcher.class);
        when(req.getPathInfo()).thenReturn("/1");
        when(req.getRequestDispatcher("/WEB-INF/views/historique.jsp")).thenReturn(vue);
        when(servlet.service.consulter(1L))
                .thenReturn(List.of())
                .thenThrow(new AccesRefuseException())
                .thenThrow(new ConsultationException("absent"));

        servlet.doGet(req, resp);
        servlet.doGet(req, resp);
        servlet.doGet(req, resp);
        doThrow(new ServletException()).when(vue).forward(req, resp);
        reset(servlet.service);
        servlet.doGet(req, resp);

        verify(resp).sendError(HttpServletResponse.SC_FORBIDDEN);
        verify(resp).sendError(HttpServletResponse.SC_NOT_FOUND);
        verify(resp).sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
    }

    @Test
    void telechargeLePdfEtGereLesErreurs() throws IOException {
        OrdonnanceServlet servlet = new OrdonnanceServlet();
        servlet.service = mock(OrdonnancePdfService.class);
        ServletOutputStream sortie = mock(ServletOutputStream.class);
        byte[] pdf = {1, 2};
        when(req.getPathInfo()).thenReturn("/7", (String) null, "/7", "/7");
        when(resp.getOutputStream()).thenReturn(sortie).thenThrow(new IOException());
        when(servlet.service.generer(7L)).thenReturn(pdf)
                .thenThrow(new AccesRefuseException()).thenReturn(pdf);

        servlet.doGet(req, resp);
        servlet.doGet(req, resp);
        servlet.doGet(req, resp);
        servlet.doGet(req, resp);

        verify(sortie).write(pdf);
        verify(resp).sendError(HttpServletResponse.SC_NOT_FOUND);
        verify(resp).sendError(HttpServletResponse.SC_FORBIDDEN);
        verify(resp).sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
    }
}
