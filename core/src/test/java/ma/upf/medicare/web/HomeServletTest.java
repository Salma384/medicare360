package ma.upf.medicare.web;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.annotation.ServletSecurity;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.security.Principal;
import java.util.List;
import java.util.Locale;
import org.junit.jupiter.api.Test;

class HomeServletTest {

    @Test
    void declaresServerSideServletSecurityForAllSevenRoles() {
        ServletSecurity security = HomeServlet.class.getAnnotation(ServletSecurity.class);
        assertNotNull(security);
        assertArrayEquals(
                new String[]{"ADMIN", "MEDECIN", "INFIRMIER", "PHARMACIEN", "LABORANTIN", "COMPTABLE", "PATIENT"},
                security.value().rolesAllowed()
        );
    }

    @Test
    void forwardsToHomeJspWithUserRoleAndLocaleAttributes() throws Exception {
        HomeServlet servlet = new HomeServlet();
        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpServletResponse resp = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);
        RequestDispatcher dispatcher = mock(RequestDispatcher.class);
        Principal principal = () -> "fatima.zahra";

        when(req.getParameter("lang")).thenReturn("en");
        when(req.getSession(false)).thenReturn(null);
        when(req.getSession(true)).thenReturn(session);
        when(req.getUserPrincipal()).thenReturn(principal);
        when(req.isUserInRole("INFIRMIER")).thenReturn(true);
        when(req.getRequestDispatcher(HomeServlet.HOME_VIEW)).thenReturn(dispatcher);

        servlet.doGet(req, resp);

        verify(session).setAttribute(HomeServlet.SESSION_LOCALE_ATTR, Locale.ENGLISH);
        verify(req).setAttribute("currentLocale", "en");
        verify(req).setAttribute("principalName", "fatima.zahra");
        verify(req).setAttribute("userRoles", List.of("INFIRMIER"));
        verify(req).setAttribute("primaryRole", "INFIRMIER");
        verify(req).setAttribute(eq("menuItems"), anyList());
        verify(dispatcher).forward(req, resp);
    }

    @Test
    void ignoresInvalidLangParameterAndKeepsSessionLocale() throws Exception {
        HomeServlet servlet = new HomeServlet();
        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpServletResponse resp = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);
        RequestDispatcher dispatcher = mock(RequestDispatcher.class);

        when(req.getParameter("lang")).thenReturn("es");
        when(req.getSession(false)).thenReturn(session);
        when(session.getAttribute(HomeServlet.SESSION_LOCALE_ATTR)).thenReturn(Locale.ENGLISH);
        when(req.getUserPrincipal()).thenReturn(() -> "admin1");
        when(req.isUserInRole("ADMIN")).thenReturn(true);
        when(req.getRequestDispatcher(HomeServlet.HOME_VIEW)).thenReturn(dispatcher);

        servlet.doGet(req, resp);

        verify(req).setAttribute("currentLocale", "en");
        verify(dispatcher).forward(req, resp);
    }

    @Test
    void defaultsToFrenchWhenNoLangAndNoSessionLocale() throws Exception {
        HomeServlet servlet = new HomeServlet();
        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpServletResponse resp = mock(HttpServletResponse.class);
        RequestDispatcher dispatcher = mock(RequestDispatcher.class);

        when(req.getParameter("lang")).thenReturn(null);
        when(req.getSession(false)).thenReturn(null);
        when(req.getLocale()).thenReturn(Locale.GERMAN);
        when(req.getUserPrincipal()).thenReturn(() -> "patient1");
        when(req.isUserInRole("PATIENT")).thenReturn(true);
        when(req.getRequestDispatcher(HomeServlet.HOME_VIEW)).thenReturn(dispatcher);

        servlet.doGet(req, resp);

        verify(req).setAttribute("currentLocale", "fr");
        verify(dispatcher).forward(req, resp);
    }
}
