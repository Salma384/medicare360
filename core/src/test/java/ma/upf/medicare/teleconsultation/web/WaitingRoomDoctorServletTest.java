package ma.upf.medicare.teleconsultation.web;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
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

class WaitingRoomDoctorServletTest {

    @Test
    void restrictsDoctorEndpointToMedecinRoleOnly() {
        ServletSecurity security = WaitingRoomDoctorServlet.class.getAnnotation(ServletSecurity.class);
        assertNotNull(security);
        assertArrayEquals(new String[]{"MEDECIN"}, security.value().rolesAllowed());
    }

    @Test
    void allowsAuthorizedDoctorToMarkReady() throws Exception {
        WaitingRoomService service = mock(WaitingRoomService.class);
        WaitingRoomDoctorServlet servlet = new WaitingRoomDoctorServlet(service);

        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpServletResponse resp = mock(HttpServletResponse.class);
        StringWriter body = new StringWriter();

        when(req.getUserPrincipal()).thenReturn(() -> "med-1");
        when(req.getParameter("action")).thenReturn("ready");
        when(req.getParameter("rdvId")).thenReturn("rdv-1");
        when(resp.getWriter()).thenReturn(new PrintWriter(body));
        when(service.marquerMedecinPret("med-1", "rdv-1")).thenReturn(new PositionAttenteDto(
                "rdv-1", "med-1", "Dr. Alami", "Cardiologie",
                StatutTeleconsultation.MEDECIN_PRET, 1, 0, 1, 0L,
                Instant.now(), Instant.now()));

        servlet.doPost(req, resp);

        verify(resp).setStatus(HttpServletResponse.SC_OK);
        assertTrue(body.toString().contains("\"statut\":\"MEDECIN_PRET\""));
    }

    @Test
    void rejectsDoctorModifyingAnotherDoctorsQueue() throws Exception {
        WaitingRoomService service = mock(WaitingRoomService.class);
        WaitingRoomDoctorServlet servlet = new WaitingRoomDoctorServlet(service);

        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpServletResponse resp = mock(HttpServletResponse.class);
        StringWriter body = new StringWriter();

        when(req.getUserPrincipal()).thenReturn(() -> "med-intruder");
        when(req.getParameter("action")).thenReturn("start");
        when(req.getParameter("rdvId")).thenReturn("rdv-1");
        when(resp.getWriter()).thenReturn(new PrintWriter(body));
        when(service.demarrerConsultation("med-intruder", "rdv-1"))
                .thenThrow(new WaitingRoomException(ErrorCode.NON_AUTORISE, "Forbidden"));

        servlet.doPost(req, resp);

        verify(resp).setStatus(HttpServletResponse.SC_FORBIDDEN);
        assertTrue(body.toString().contains("NON_AUTORISE"));
    }
}
