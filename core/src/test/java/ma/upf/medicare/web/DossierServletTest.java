package ma.upf.medicare.web;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import ma.upf.medicare.dossier.DossierService;
import ma.upf.medicare.security.AccesRefuseException;
import ma.upf.medicare.security.DelegationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class DossierServletTest {
    final DossierServlet servlet = new DossierServlet();
    final HttpServletRequest req = mock(HttpServletRequest.class);
    final HttpServletResponse resp = mock(HttpServletResponse.class);
    final RequestDispatcher vue = mock(RequestDispatcher.class);

    @BeforeEach
    void preparer() {
        servlet.dossiers = mock(DossierService.class);
        servlet.delegations = mock(DelegationService.class);
        when(req.getPathInfo()).thenReturn("/1");
        when(req.getParameter("confrere")).thenReturn("medecin2");
        when(req.getParameter("jours")).thenReturn("7");
        when(req.getRequestDispatcher(anyString())).thenReturn(vue);
    }

    @Test
    void afficheLeDossier() throws ServletException, IOException {
        servlet.doGet(req, resp);
        verify(vue).forward(req, resp);
    }

    @Test
    void refuseLAcces() throws IOException {
        when(servlet.dossiers.consulter(1L)).thenThrow(new AccesRefuseException());
        servlet.doGet(req, resp);
        verify(resp).sendError(403);
    }

    @Test
    void identifiantInvalide() throws IOException {
        when(req.getPathInfo()).thenReturn(null);
        servlet.doGet(req, resp);
        verify(resp).sendError(404);
    }

    @Test
    void erreurDeVue() throws ServletException, IOException {
        doThrow(new ServletException()).when(vue).forward(req, resp);
        doThrow(new IOException()).when(resp).sendError(500);
        servlet.doGet(req, resp);
        verify(resp).sendError(500);
    }

    @Test
    void delegueEtRedirige() throws IOException {
        when(req.getRequestURI()).thenReturn("/medicare/dossiers/1");
        servlet.doPost(req, resp);
        verify(servlet.delegations).deleguer(1L, "medecin2", 7);
        verify(resp).sendRedirect("/medicare/dossiers/1");
    }

    @Test
    void delegationRefuseeOuInvalide() throws IOException {
        doThrow(new AccesRefuseException()).when(servlet.delegations).deleguer(1L, "medecin2", 7);
        servlet.doPost(req, resp);
        verify(resp).sendError(403);
        when(req.getParameter("jours")).thenReturn("abc");
        servlet.doPost(req, resp);
        verify(resp).sendError(400);
    }

    @Test
    void erreurDeRedirection() throws IOException {
        doThrow(new IOException()).when(resp).sendRedirect(any());
        servlet.doPost(req, resp);
        verify(resp).sendError(500);
    }
}
