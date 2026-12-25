package ma.upf.medicare.teleconsultation.web;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.annotation.ServletSecurity;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import ma.upf.medicare.teleconsultation.model.PositionAttenteDto;
import ma.upf.medicare.teleconsultation.model.StatutTeleconsultation;
import ma.upf.medicare.teleconsultation.model.WaitingRoomException;
import ma.upf.medicare.teleconsultation.model.WaitingRoomException.ErrorCode;
import ma.upf.medicare.teleconsultation.service.WaitingRoomService;
import ma.upf.medicare.teleconsultation.spi.TeleconsultationAppointmentProvider;
import org.junit.jupiter.api.Test;

class WaitingRoomServletTest {

    @Test
    void restrictsAccessToPatientRoleServerSide() {
        ServletSecurity security = WaitingRoomServlet.class.getAnnotation(ServletSecurity.class);
        assertNotNull(security);
        assertArrayEquals(new String[]{"PATIENT"}, security.value().rolesAllowed());
    }

    @Test
    void doGetForwardsPositionToWaitingRoomJsp() throws Exception {
        WaitingRoomService service = mock(WaitingRoomService.class);
        TeleconsultationAppointmentProvider provider = mock(TeleconsultationAppointmentProvider.class);
        WaitingRoomServlet servlet = new WaitingRoomServlet(service, provider);

        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpServletResponse resp = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);
        RequestDispatcher dispatcher = mock(RequestDispatcher.class);

        PositionAttenteDto dto = new PositionAttenteDto(
                "rdv-1", "med-1", "Dr. Alami", "Cardiologie",
                StatutTeleconsultation.EN_ATTENTE, 2, 1, 3, 15L,
                Instant.now(), Instant.now());

        when(req.getUserPrincipal()).thenReturn(() -> "patient1");
        when(req.getParameter("lang")).thenReturn("en");
        when(req.getParameter("rdvId")).thenReturn("rdv-1");
        when(req.getSession(false)).thenReturn(null);
        when(req.getSession(true)).thenReturn(session);
        when(provider.findUpcomingForPatient("patient1")).thenReturn(List.of());
        when(service.consulterPosition("patient1", "rdv-1")).thenReturn(dto);
        when(req.getRequestDispatcher(WaitingRoomServlet.VIEW_PATH)).thenReturn(dispatcher);

        servlet.doGet(req, resp);

        verify(session).setAttribute(WaitingRoomServlet.SESSION_LOCALE_ATTR, Locale.ENGLISH);
        verify(req).setAttribute("currentLocale", "en");
        verify(req).setAttribute("positionInfo", dto);
        verify(dispatcher).forward(req, resp);
    }

    @Test
    void doGetReturnsForbiddenWhenPatientAccessesAnotherPatientsQueue() throws Exception {
        WaitingRoomService service = mock(WaitingRoomService.class);
        TeleconsultationAppointmentProvider provider = mock(TeleconsultationAppointmentProvider.class);
        WaitingRoomServlet servlet = new WaitingRoomServlet(service, provider);

        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpServletResponse resp = mock(HttpServletResponse.class);

        when(req.getUserPrincipal()).thenReturn(() -> "patient1");
        when(req.getParameter("rdvId")).thenReturn("rdv-other");
        when(req.getLocale()).thenReturn(Locale.FRENCH);
        when(provider.findUpcomingForPatient("patient1")).thenReturn(List.of());
        when(service.consulterPosition("patient1", "rdv-other"))
                .thenThrow(new WaitingRoomException(ErrorCode.NON_AUTORISE, "Forbidden"));
        when(resp.isCommitted()).thenReturn(true);

        servlet.doGet(req, resp);

        verify(resp).sendError(HttpServletResponse.SC_FORBIDDEN, "Accès refusé à cette file d'attente");
    }

    @Test
    void doPostJoinRedirectsWithPrgAndFlashMessage() throws Exception {
        WaitingRoomService service = mock(WaitingRoomService.class);
        TeleconsultationAppointmentProvider provider = mock(TeleconsultationAppointmentProvider.class);
        WaitingRoomServlet servlet = new WaitingRoomServlet(service, provider);

        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpServletResponse resp = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);

        when(req.getUserPrincipal()).thenReturn(() -> "patient1");
        when(req.getParameter("action")).thenReturn("join");
        when(req.getParameter("rdvId")).thenReturn("rdv-1");
        when(req.getSession(true)).thenReturn(session);
        when(req.getContextPath()).thenReturn("/medicare");

        servlet.doPost(req, resp);

        verify(service).rejoindreFile("patient1", "rdv-1");
        verify(session).setAttribute(WaitingRoomServlet.SESSION_FLASH_ATTR, "waiting.msg.joined");
        verify(resp).sendRedirect("/medicare/teleconsultation/attente?rdvId=rdv-1");
    }
}
