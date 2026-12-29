package ma.upf.medicare.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import jakarta.ejb.EJBException;
import jakarta.enterprise.inject.Instance;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.security.Principal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import ma.upf.medicare.agenda.AgendaException;
import ma.upf.medicare.agenda.AgendaService;
import ma.upf.medicare.agenda.CreneauDTO;
import ma.upf.medicare.agenda.ListeAttenteService;
import ma.upf.medicare.agenda.MedecinDTO;
import ma.upf.medicare.agenda.PortailRendezVous;
import ma.upf.medicare.agenda.ReservationService;
import ma.upf.medicare.security.AccesRefuseException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RendezVousServletTest {
    private final RendezVousServlet servlet = new RendezVousServlet();
    private final HttpServletRequest req = mock(HttpServletRequest.class);
    private final HttpServletResponse resp = mock(HttpServletResponse.class);
    private final HttpSession session = mock(HttpSession.class);
    private final RequestDispatcher vue = mock(RequestDispatcher.class);
    private final ReservationService reservation = mock(ReservationService.class);

    @BeforeEach
    @SuppressWarnings("unchecked")
    void preparer() {
        servlet.reservations = mock(Instance.class);
        servlet.agenda = mock(AgendaService.class);
        servlet.attente = mock(ListeAttenteService.class);
        servlet.portail = mock(PortailRendezVous.class);
        when(servlet.reservations.get()).thenReturn(reservation);
        Principal compte = () -> "medecin1";
        when(req.getUserPrincipal()).thenReturn(compte);
        when(req.isUserInRole("MEDECIN")).thenReturn(true);
        when(req.getSession()).thenReturn(session);
        when(req.getRequestDispatcher("/WEB-INF/views/rendezvous.jsp")).thenReturn(vue);
    }

    private void parametre(String nom, String valeur) {
        when(req.getParameter(nom)).thenReturn(valeur);
    }

    @Test
    void parcourtLesEtapesDeReservation() throws ServletException, IOException {
        parametre("action", "specialite");
        parametre("specialite", "Cardiologie");
        when(reservation.choisirSpecialite("Cardiologie"))
                .thenReturn(List.of(new MedecinDTO(2L, "A", "B")));
        servlet.doPost(req, resp);

        RendezVousServlet.Assistant a = new RendezVousServlet.Assistant();
        a.reservation = reservation;
        when(session.getAttribute(RendezVousServlet.ASSISTANT)).thenReturn(a);
        parametre("action", "medecin");
        parametre("medecin", "2");
        parametre("jour", "2030-01-07");
        when(servlet.agenda.libres(2L, LocalDate.of(2030, 1, 7))).thenReturn(
                List.of(new CreneauDTO(5L, LocalDateTime.of(2030, 1, 7, 9, 0), 30)));
        servlet.doPost(req, resp);

        parametre("action", "confirmer");
        parametre("creneau", "5");
        parametre("patient", "1");
        servlet.doPost(req, resp);

        verify(reservation).choisirCreneau(5L);
        verify(reservation).confirmer(1L);
        verify(session).removeAttribute(RendezVousServlet.ASSISTANT);
        verify(vue, times(3)).forward(req, resp);
    }

    @Test
    void execuleLesAutresActions() {
        parametre("medecin", "2");
        parametre("patient", "1");
        parametre("id", "8");
        parametre("jour", "2030-01-07");
        when(servlet.portail.medecinConnecte()).thenReturn(2L);
        for (String action : List.of("attente", "presence", "annuler", "accepter", "generer")) {
            parametre("action", action);
            servlet.doPost(req, resp);
        }

        verify(servlet.attente).inscrire(2L, 1L);
        verify(servlet.attente).confirmerPresence(8L);
        verify(servlet.attente).annuler(8L);
        verify(servlet.attente).accepter(8L);
        verify(servlet.agenda).generer(2L, LocalDate.of(2030, 1, 7),
                LocalTime.of(9, 0), LocalTime.of(12, 0), 30);
    }

    @Test
    void afficheLesErreurs() throws IOException {
        parametre("action", "confirmer");
        servlet.doPost(req, resp);
        parametre("action", "annuler");
        parametre("id", "x");
        servlet.doPost(req, resp);
        parametre("id", "8");
        doThrow(new AgendaException("trop tard")).doThrow(new EJBException())
                .doThrow(new AccesRefuseException()).when(servlet.attente).annuler(8L);
        servlet.doPost(req, resp);
        servlet.doPost(req, resp);
        servlet.doPost(req, resp);

        verify(req).setAttribute("saisieInvalide", true);
        verify(req).setAttribute("erreur", "trop tard");
        verify(req, times(2)).setAttribute("sessionExpiree", true);
        verify(resp).sendError(HttpServletResponse.SC_FORBIDDEN);
    }

    @Test
    void chargeLaListeDuPatient() {
        parametre("patient", "1");
        servlet.doGet(req, resp);
        parametre("patient", "abc");
        servlet.doGet(req, resp);

        verify(servlet.portail).rendezVous(1L);
        verify(servlet.portail).propositions(any());
        verify(req).setAttribute("saisieInvalide", true);
    }

    @Test
    void clotureEtGereLesAbsencesDuMedecin() {
        parametre("id", "8");
        parametre("patient", "1");
        parametre("debut", "2030-02-01");
        parametre("fin", "2030-02-03");
        parametre("jour", "2030-05-01");
        parametre("libelle", "Fête");
        when(servlet.portail.medecinConnecte()).thenReturn(2L);
        for (String action : List.of("honore", "absent", "conge", "ferie")) {
            parametre("action", action);
            servlet.doPost(req, resp);
        }

        verify(servlet.attente).cloturer(8L, true);
        verify(servlet.attente).cloturer(8L, false);
        verify(servlet.agenda).ajouterConge(2L, LocalDate.of(2030, 2, 1), LocalDate.of(2030, 2, 3));
        verify(servlet.agenda).ajouterJourFerie(LocalDate.of(2030, 5, 1), "Fête");
    }
}
