package ma.upf.medicare.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import ma.upf.medicare.admin.UtilisateurService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class UtilisateurServletTest {
    private final UtilisateurServlet servlet = new UtilisateurServlet();
    private final HttpServletRequest req = mock(HttpServletRequest.class);
    private final HttpServletResponse resp = mock(HttpServletResponse.class);
    private final RequestDispatcher vue = mock(RequestDispatcher.class);

    @BeforeEach
    void preparer() {
        servlet.service = mock(UtilisateurService.class);
        when(req.getRequestDispatcher("/WEB-INF/views/utilisateurs.jsp")).thenReturn(vue);
        when(req.getUserPrincipal()).thenReturn(() -> "admin1");
        when(req.getParameter("id")).thenReturn("id");
    }

    @Test
    void afficheLaListeMemeSiKeycloakEchoue() throws Exception {
        servlet.doGet(req, resp);
        when(servlet.service.lister(any())).thenThrow(new IllegalStateException());
        servlet.doGet(req, resp);

        verify(req).setAttribute("erreur", "Keycloak est indisponible ou mal configuré.");
    }

    @Test
    void repond500SiLaVueEchoue() throws Exception {
        doThrow(new ServletException()).when(vue).forward(req, resp);

        servlet.doGet(req, resp);

        verify(resp).setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
    }

    @Test
    void executeChaqueAction() {
        for (String action : new String[] {"creer", "role", "activer", "desactiver"}) {
            when(req.getParameter("action")).thenReturn(action);
            servlet.doPost(req, resp);
        }

        verify(servlet.service).activer("id", true, "admin1");
        verify(servlet.service).activer("id", false, "admin1");
    }

    @Test
    void refuseUneActionInconnue() {
        servlet.doPost(req, resp);

        verify(resp).setStatus(HttpServletResponse.SC_BAD_REQUEST);
    }

    @Test
    void repond500SiLaRedirectionEchoue() throws Exception {
        when(req.getParameter("action")).thenReturn("activer");
        doThrow(new IOException()).when(resp).sendRedirect(any());
        when(req.getRequestURI()).thenReturn("/admin/utilisateurs");

        servlet.doPost(req, resp);

        verify(resp).setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
    }
}
