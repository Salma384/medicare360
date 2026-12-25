package ma.upf.medicare.teleconsultation.web;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import jakarta.servlet.annotation.ServletSecurity;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.time.Instant;
import ma.upf.medicare.teleconsultation.model.PositionAttenteDto;
import ma.upf.medicare.teleconsultation.model.StatutTeleconsultation;
import ma.upf.medicare.teleconsultation.model.WaitingRoomException;
import ma.upf.medicare.teleconsultation.model.WaitingRoomException.ErrorCode;
import ma.upf.medicare.teleconsultation.service.WaitingRoomService;
import org.junit.jupiter.api.Test;

class WaitingRoomStatusServletTest {

    @Test
    void restrictsEndpointToPatientRoleServerSide() {
        ServletSecurity security = WaitingRoomStatusServlet.class.getAnnotation(ServletSecurity.class);
        assertNotNull(security);
        assertArrayEquals(new String[]{"PATIENT"}, security.value().rolesAllowed());
    }

    @Test
    void returnsJsonStatusWithoutExposingOtherPatientsData() throws Exception {
        WaitingRoomService service = mock(WaitingRoomService.class);
        WaitingRoomStatusServlet servlet = new WaitingRoomStatusServlet(service);

        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpServletResponse resp = mock(HttpServletResponse.class);
        StringWriter body = new StringWriter();

        when(req.getUserPrincipal()).thenReturn(() -> "patient1");
        when(req.getParameter("rdvId")).thenReturn("rdv-1");
        when(resp.getWriter()).thenReturn(new PrintWriter(body));
        when(service.consulterPosition("patient1", "rdv-1")).thenReturn(new PositionAttenteDto(
                "rdv-1", "med-1", "Dr. Alami", "Cardiologie",
                StatutTeleconsultation.MEDECIN_PRET, 1, 0, 2, 0L,
                Instant.parse("2026-12-24T10:00:00Z"),
                Instant.parse("2026-12-24T10:05:00Z")));

        servlet.doGet(req, resp);

        verify(resp).setStatus(HttpServletResponse.SC_OK);
        verify(resp).setHeader("Cache-Control", "no-store");
        String json = body.toString();
        assertTrue(json.contains("\"statut\":\"MEDECIN_PRET\""));
        assertTrue(json.contains("\"position\":1"));
        assertTrue(json.contains("\"patientsDevant\":0"));
        assertTrue(json.contains("\"tempsAttenteEstimeMinutes\":0"));
        assertFalse(json.contains("patient2"));
    }

    @Test
    void returns403OnUnauthorizedQueueAccess() throws Exception {
        WaitingRoomService service = mock(WaitingRoomService.class);
        WaitingRoomStatusServlet servlet = new WaitingRoomStatusServlet(service);

        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpServletResponse resp = mock(HttpServletResponse.class);
        StringWriter body = new StringWriter();

        when(req.getUserPrincipal()).thenReturn(() -> "patient1");
        when(req.getParameter("rdvId")).thenReturn("rdv-other");
        when(resp.getWriter()).thenReturn(new PrintWriter(body));
        when(service.consulterPosition("patient1", "rdv-other"))
                .thenThrow(new WaitingRoomException(ErrorCode.NON_AUTORISE, "Forbidden"));

        servlet.doGet(req, resp);

        verify(resp).setStatus(HttpServletResponse.SC_FORBIDDEN);
        assertTrue(body.toString().contains("NON_AUTORISE"));
    }
}
