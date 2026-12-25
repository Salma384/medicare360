package ma.upf.medicare.teleconsultation.chat.web;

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
import java.util.List;
import java.util.Locale;
import ma.upf.medicare.teleconsultation.chat.model.ChatException;
import ma.upf.medicare.teleconsultation.chat.model.ChatException.ErrorCode;
import ma.upf.medicare.teleconsultation.chat.model.ChatHistoryPageDto;
import ma.upf.medicare.teleconsultation.chat.model.TeleconsultationSessionDto;
import ma.upf.medicare.teleconsultation.chat.service.ChatService;
import org.junit.jupiter.api.Test;

class TeleconsultationChatServletTest {

    @Test
    void restrictsAccessToMedecinAndPatientRoles() {
        ServletSecurity security = TeleconsultationChatServlet.class.getAnnotation(ServletSecurity.class);
        assertNotNull(security);
        assertArrayEquals(new String[]{"MEDECIN", "PATIENT"}, security.value().rolesAllowed());
    }

    @Test
    void forwardsAuthorizedSessionAndHistoryToChatJsp() throws Exception {
        ChatService service = mock(ChatService.class);
        TeleconsultationChatServlet servlet = new TeleconsultationChatServlet(service);

        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpServletResponse resp = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);
        RequestDispatcher dispatcher = mock(RequestDispatcher.class);

        TeleconsultationSessionDto sessionDto = new TeleconsultationSessionDto(
                "cons-1", "rdv-1", "patient1", "Amine", "medecin1", "Dr. Bennani", true);
        ChatHistoryPageDto history = new ChatHistoryPageDto("cons-1", 0, 30, 0L, false, List.of());

        when(req.getUserPrincipal()).thenReturn(() -> "patient1");
        when(req.isUserInRole("PATIENT")).thenReturn(true);
        when(req.getParameter("lang")).thenReturn("en");
        when(req.getParameter("consultationId")).thenReturn("cons-1");
        when(req.getSession(false)).thenReturn(null);
        when(req.getSession(true)).thenReturn(session);
        when(service.requireAuthorizedSession("cons-1", "patient1", "PATIENT")).thenReturn(sessionDto);
        when(service.getHistory("patient1", "PATIENT", "cons-1", 0, ChatService.DEFAULT_PAGE_SIZE)).thenReturn(history);
        when(req.getRequestDispatcher(TeleconsultationChatServlet.VIEW_PATH)).thenReturn(dispatcher);

        servlet.doGet(req, resp);

        verify(req).setAttribute("interlocutorName", "Dr. Bennani");
        verify(req).setAttribute("chatSession", sessionDto);
        verify(req).setAttribute("historyPage", history);
        verify(dispatcher).forward(req, resp);
    }

    @Test
    void returnsForbiddenWhenUserIsNotAuthorizedForConsultation() throws Exception {
        ChatService service = mock(ChatService.class);
        TeleconsultationChatServlet servlet = new TeleconsultationChatServlet(service);

        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpServletResponse resp = mock(HttpServletResponse.class);

        when(req.getUserPrincipal()).thenReturn(() -> "patient-other");
        when(req.isUserInRole("PATIENT")).thenReturn(true);
        when(req.getParameter("consultationId")).thenReturn("cons-1");
        when(req.getLocale()).thenReturn(Locale.FRENCH);
        when(service.requireAuthorizedSession("cons-1", "patient-other", "PATIENT"))
                .thenThrow(new ChatException(ErrorCode.NON_AUTORISE, "Forbidden"));

        servlet.doGet(req, resp);

        verify(resp).sendError(HttpServletResponse.SC_FORBIDDEN, "Accès refusé à cette conversation");
    }
}
