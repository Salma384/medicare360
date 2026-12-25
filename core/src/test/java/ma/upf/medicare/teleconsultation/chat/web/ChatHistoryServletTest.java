package ma.upf.medicare.teleconsultation.chat.web;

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
import java.util.List;
import ma.upf.medicare.teleconsultation.chat.model.ChatException;
import ma.upf.medicare.teleconsultation.chat.model.ChatException.ErrorCode;
import ma.upf.medicare.teleconsultation.chat.model.ChatHistoryPageDto;
import ma.upf.medicare.teleconsultation.chat.model.ChatMessageDto;
import ma.upf.medicare.teleconsultation.chat.service.ChatService;
import org.junit.jupiter.api.Test;

class ChatHistoryServletTest {

    @Test
    void restrictsEndpointToMedecinAndPatientRoles() {
        ServletSecurity security = ChatHistoryServlet.class.getAnnotation(ServletSecurity.class);
        assertNotNull(security);
        assertArrayEquals(new String[]{"MEDECIN", "PATIENT"}, security.value().rolesAllowed());
    }

    @Test
    void returnsPaginatedHistoryJson() throws Exception {
        ChatService service = mock(ChatService.class);
        ChatHistoryServlet servlet = new ChatHistoryServlet(service);

        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpServletResponse resp = mock(HttpServletResponse.class);
        StringWriter body = new StringWriter();

        when(req.getUserPrincipal()).thenReturn(() -> "medecin1");
        when(req.isUserInRole("MEDECIN")).thenReturn(true);
        when(req.getParameter("consultationId")).thenReturn("cons-1");
        when(req.getParameter("page")).thenReturn("1");
        when(req.getParameter("size")).thenReturn("10");
        when(resp.getWriter()).thenReturn(new PrintWriter(body));
        when(service.getHistory("medecin1", "MEDECIN", "cons-1", 1, 10)).thenReturn(
                new ChatHistoryPageDto("cons-1", 1, 10, 12L, false, List.of(
                        new ChatMessageDto(11L, "cons-1", "medecin1", "MEDECIN", "Suivi ok", Instant.parse("2026-12-25T11:00:00Z"))
                )));

        servlet.doGet(req, resp);

        verify(resp).setStatus(HttpServletResponse.SC_OK);
        String json = body.toString();
        assertTrue(json.contains("\"consultationId\":\"cons-1\""));
        assertTrue(json.contains("\"Suivi ok\""));
    }

    @Test
    void returnsForbiddenOnUnauthorizedHistoryAccess() throws Exception {
        ChatService service = mock(ChatService.class);
        ChatHistoryServlet servlet = new ChatHistoryServlet(service);

        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpServletResponse resp = mock(HttpServletResponse.class);
        StringWriter body = new StringWriter();

        when(req.getUserPrincipal()).thenReturn(() -> "patient1");
        when(req.isUserInRole("PATIENT")).thenReturn(true);
        when(req.getParameter("consultationId")).thenReturn("cons-other");
        when(resp.getWriter()).thenReturn(new PrintWriter(body));
        when(service.getHistory("patient1", "PATIENT", "cons-other", 0, ChatService.DEFAULT_PAGE_SIZE))
                .thenThrow(new ChatException(ErrorCode.NON_AUTORISE, "Forbidden"));

        servlet.doGet(req, resp);

        verify(resp).setStatus(HttpServletResponse.SC_FORBIDDEN);
        assertTrue(body.toString().contains("NON_AUTORISE"));
    }
}
