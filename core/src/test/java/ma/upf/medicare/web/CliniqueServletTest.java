package ma.upf.medicare.web;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import ma.upf.medicare.admin.AdministrationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class CliniqueServletTest {
    final CliniqueServlet servlet = new CliniqueServlet();
    final HttpServletRequest req = mock(HttpServletRequest.class);
    final HttpServletResponse resp = mock(HttpServletResponse.class);
    final RequestDispatcher vue = mock(RequestDispatcher.class);

    @BeforeEach
    void preparer() {
        servlet.service = mock(AdministrationService.class);
        when(req.getRequestDispatcher(anyString())).thenReturn(vue);
        when(req.getParameter("nom")).thenReturn("Radiologie");
        when(req.getRequestURI()).thenReturn("/medicare/admin/cliniques");
    }

    @Test
    void afficheLaPage() throws ServletException, IOException {
        servlet.doGet(req, resp);
        verify(vue).forward(req, resp);
        doThrow(new ServletException()).when(vue).forward(req, resp);
        servlet.doGet(req, resp);
        verify(resp).setStatus(500);
    }

    @Test
    void ajouteUneCliniquePuisUnService() throws IOException {
        when(req.getParameter("ville")).thenReturn("Fès");
        servlet.doPost(req, resp);
        verify(servlet.service).ajouterClinique("Radiologie", "Fès");
        when(req.getParameter("clinique")).thenReturn("1");
        servlet.doPost(req, resp);
        verify(servlet.service).ajouterService(1L, "Radiologie");
        verify(resp, times(2)).sendRedirect("/medicare/admin/cliniques");
    }

    @Test
    void gereLesErreurs() throws IOException {
        when(req.getParameter("clinique")).thenReturn("abc");
        servlet.doPost(req, resp);
        verify(resp).setStatus(400);
        when(req.getParameter("clinique")).thenReturn("1");
        doThrow(new IOException()).when(resp).sendRedirect(any());
        servlet.doPost(req, resp);
        verify(resp).setStatus(500);
    }
}
