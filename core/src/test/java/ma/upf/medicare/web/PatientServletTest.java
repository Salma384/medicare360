package ma.upf.medicare.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import java.io.IOException;
import java.security.Principal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import ma.upf.medicare.dossier.DossierService;
import ma.upf.medicare.patient.PatientDTO;
import ma.upf.medicare.patient.PatientException;
import ma.upf.medicare.patient.PatientService;
import ma.upf.medicare.security.AccesRefuseException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PatientServletTest {
    private final PatientServlet servlet = new PatientServlet();
    private final HttpServletRequest req = mock(HttpServletRequest.class);
    private final HttpServletResponse resp = mock(HttpServletResponse.class);
    private final RequestDispatcher vue = mock(RequestDispatcher.class);
    private final PatientDTO patient = new PatientDTO(1L, 0, "AB1", "Alami", "Sara",
            LocalDate.of(2000, 1, 1), null, null, null, null, null, false);

    @BeforeEach
    void preparer() {
        servlet.patients = mock(PatientService.class);
        servlet.dossiers = mock(DossierService.class);
        servlet.validator = mock(Validator.class);
        Principal compte = () -> "medecin1";
        when(req.getUserPrincipal()).thenReturn(compte);
        when(req.isUserInRole("MEDECIN")).thenReturn(true);
        when(req.getSession()).thenReturn(mock(HttpSession.class));
        when(req.getRequestURI()).thenReturn("/patients");
        when(req.getRequestDispatcher("/WEB-INF/views/patients.jsp")).thenReturn(vue);
    }

    private void parametre(String nom, String valeur) {
        when(req.getParameter(nom)).thenReturn(valeur);
    }

    @Test
    void creeModifieEtArchive() throws IOException {
        parametre("dateNaissance", "2000-01-01");
        when(servlet.patients.creer(any())).thenReturn(patient);
        parametre("action", "creer");
        servlet.doPost(req, resp);
        parametre("id", "1");
        parametre("version", "0");
        parametre("action", "modifier");
        servlet.doPost(req, resp);
        parametre("action", "archiver");
        servlet.doPost(req, resp);
        parametre("action", "affecter");
        parametre("medecin", "2");
        servlet.doPost(req, resp);

        verify(servlet.patients).modifier(eq(1L), any());
        verify(servlet.patients).archiver(1L);
        verify(servlet.patients).affecterMedecin(1L, 2L);
        verify(resp).sendRedirect("/patients?ok=1");
        verify(resp, times(3)).sendRedirect("/patients?ok=1&id=1");
    }

    @Test
    void completeLeDossier() throws IOException {
        parametre("action", "dossier");
        parametre("id", "1");
        parametre("valeur", " A+ ");
        for (String type : List.of("groupe", "antecedent", "allergie", "traitement", "pathologie")) {
            parametre("type", type);
            servlet.doPost(req, resp);
        }

        verify(servlet.dossiers).definirGroupeSanguin(1L, "A+");
        verify(servlet.dossiers).ajouterAntecedent(1L, "A+");
        verify(servlet.dossiers).ajouterAllergie(1L, "A+");
        verify(servlet.dossiers).ajouterTraitement(1L, "A+");
        verify(servlet.dossiers).ajouterPathologie(1L, "A+");
    }

    @Test
    @SuppressWarnings("unchecked")
    void signaleLesErreurs() throws IOException {
        ConstraintViolation<PatientDTO> violation = mock(ConstraintViolation.class);
        when(servlet.validator.validate(any(PatientDTO.class))).thenReturn(Set.of(violation));
        when(servlet.patients.consulter(1L)).thenReturn(patient);
        parametre("action", "creer");
        servlet.doPost(req, resp);
        parametre("id", "1");
        parametre("action", "archiver");
        doThrow(new PatientException("introuvable")).doThrow(new AccesRefuseException())
                .when(servlet.patients).archiver(1L);
        servlet.doPost(req, resp);
        servlet.doPost(req, resp);

        verify(req).setAttribute("saisieInvalide", true);
        verify(req).setAttribute("erreur", "introuvable");
        verify(resp).sendError(HttpServletResponse.SC_FORBIDDEN);
    }

    @Test
    void rechercheEtAfficheUnPatient() throws ServletException, IOException {
        parametre("nom", "ala");
        when(servlet.patients.rechercher(any(), anyInt(), anyInt())).thenReturn(List.of(patient));
        servlet.doGet(req, resp);
        parametre("id", "1");
        when(servlet.patients.consulter(1L)).thenReturn(patient);
        servlet.doGet(req, resp);

        verify(req).setAttribute("page", 0);
        verify(servlet.patients).consulter(1L);
        verify(vue, times(2)).forward(req, resp);
        assertEquals("Alami", patient.nom());
    }

    @Test
    void refuseLesSaisiesInattendues() throws IOException {
        parametre("id", "1");
        when(servlet.patients.consulter(1L)).thenReturn(patient);
        parametre("action", "inconnue");
        servlet.doPost(req, resp);
        parametre("action", "dossier");
        servlet.doPost(req, resp);
        parametre("valeur", "x");
        parametre("type", "autre");
        servlet.doPost(req, resp);
        parametre("action", "creer");
        parametre("dateNaissance", "demain");
        servlet.doPost(req, resp);

        verify(req).setAttribute("erreur", "Action inconnue");
        verify(req).setAttribute("erreur", "La valeur est vide");
        verify(req).setAttribute("erreur", "Type inconnu");
        verify(req).setAttribute("saisieInvalide", true);
    }

    @Test
    void gereLesPannesDAffichage() throws ServletException, IOException {
        parametre("nouveau", "1");
        doThrow(new ServletException()).when(vue).forward(req, resp);
        doThrow(new IOException()).when(resp).sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        servlet.doGet(req, resp);
        parametre("action", "archiver");
        parametre("id", "1");
        doThrow(new IOException()).when(resp).sendRedirect("/patients?ok=1");
        servlet.doPost(req, resp);
        when(servlet.patients.medecins()).thenThrow(new AccesRefuseException());
        servlet.doGet(req, resp);

        verify(resp, times(2)).sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        verify(resp).sendError(HttpServletResponse.SC_FORBIDDEN);
    }

    @Test
    void signaleUneRechercheMalSaisie() {
        parametre("nom", "a");
        parametre("naissance", "hier");
        servlet.doGet(req, resp);
        parametre("naissance", "2000-01-01");
        parametre("medecin", "2");
        parametre("page", "1");
        when(servlet.patients.rechercher(any(), anyInt(), anyInt()))
                .thenThrow(new PatientException("refusée"));
        servlet.doGet(req, resp);

        verify(req).setAttribute("saisieInvalide", true);
        verify(req).setAttribute("erreur", "refusée");
    }

    @Test
    void enregistreUneHospitalisation() {
        servlet.historique = mock(ma.upf.medicare.consultation.HistoriqueService.class);
        parametre("action", "hospitaliser");
        parametre("id", "1");
        parametre("entree", "2030-01-02");
        parametre("motif", "Observation");
        servlet.doPost(req, resp);
        parametre("sortie", "2030-01-05");
        servlet.doPost(req, resp);

        verify(servlet.historique).hospitaliser(1L, LocalDate.of(2030, 1, 2), null, "Observation");
        verify(servlet.historique).hospitaliser(1L, LocalDate.of(2030, 1, 2),
                LocalDate.of(2030, 1, 5), "Observation");
    }
}
