package ma.upf.medicare.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.security.Principal;
import java.util.List;
import ma.upf.medicare.consultation.AnalyseService;
import ma.upf.medicare.consultation.ConsultationException;
import ma.upf.medicare.consultation.ConsultationService;
import ma.upf.medicare.consultation.OrdonnanceService;
import ma.upf.medicare.consultation.ReferentielCache;
import ma.upf.medicare.security.AccesRefuseException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ConsultationServletTest {
    private final ConsultationServlet servlet = new ConsultationServlet();
    private final HttpServletRequest req = mock(HttpServletRequest.class);
    private final HttpServletResponse resp = mock(HttpServletResponse.class);
    private final RequestDispatcher vue = mock(RequestDispatcher.class);

    @BeforeEach
    void preparer() {
        servlet.consultations = mock(ConsultationService.class);
        servlet.ordonnances = mock(OrdonnanceService.class);
        servlet.analyses = mock(AnalyseService.class);
        servlet.referentiel = mock(ReferentielCache.class);
        Principal medecin = () -> "medecin1";
        when(req.getUserPrincipal()).thenReturn(medecin);
        when(req.isUserInRole("MEDECIN")).thenReturn(true);
        when(req.getSession()).thenReturn(mock(HttpSession.class));
        when(req.getPathInfo()).thenReturn("/1");
        when(req.getRequestURI()).thenReturn("/c/1");
        when(req.getRequestDispatcher("/WEB-INF/views/consultation.jsp")).thenReturn(vue);
    }

    private void parametre(String nom, String valeur) {
        when(req.getParameter(nom)).thenReturn(valeur);
    }

    @Test
    void afficheLeFormulaire() throws ServletException, IOException {
        servlet.doGet(req, resp);

        verify(vue).forward(req, resp);
    }

    @Test
    void enregistreUneConsultation() throws IOException {
        parametre("action", "consultation");
        parametre("temperature", "37,5");
        parametre("pouls", "70");
        when(servlet.consultations.creer(any())).thenReturn(4L);

        servlet.doPost(req, resp);

        verify(resp).sendRedirect("/c/1?consultation=4&ok=1");
    }

    @Test
    void prescritEtDemandeDesAnalyses() throws IOException {
        parametre("consultation", "4");
        parametre("action", "ordonnance");
        when(req.getParameterValues("medicament")).thenReturn(new String[] {"paracetamol", ""});
        when(req.getParameterValues("posologie")).thenReturn(new String[] {"3 par jour", ""});
        when(req.getParameterValues("duree")).thenReturn(new String[] {"5", ""});
        when(servlet.ordonnances.prescrire(any())).thenReturn(9L);
        servlet.doPost(req, resp);

        parametre("action", "analyses");
        parametre("examens", "NFS\n\nCRP");
        servlet.doPost(req, resp);

        verify(resp).sendRedirect("/c/1?consultation=4&ok=1&ordonnance=9");
        verify(servlet.analyses).demander(4L, List.of("NFS", "CRP"));
    }

    @Test
    void afficheLesErreursDansLaPage() throws ServletException, IOException {
        parametre("action", "consultation");
        when(servlet.consultations.creer(any())).thenThrow(new ConsultationException("incomplet"));
        servlet.doPost(req, resp);
        parametre("temperature", "chaud");
        servlet.doPost(req, resp);

        verify(req).setAttribute("erreur", "incomplet");
        verify(req).setAttribute("saisieInvalide", true);
        verify(vue, times(2)).forward(req, resp);
    }

    @Test
    void refuseLAccesEtLAdresseInvalide() throws IOException {
        parametre("action", "consultation");
        when(servlet.consultations.creer(any())).thenThrow(new AccesRefuseException());
        servlet.doPost(req, resp);
        when(req.getPathInfo()).thenReturn((String) null);
        servlet.doGet(req, resp);

        verify(resp).sendError(HttpServletResponse.SC_FORBIDDEN);
        verify(resp).sendError(HttpServletResponse.SC_NOT_FOUND);
    }
}
