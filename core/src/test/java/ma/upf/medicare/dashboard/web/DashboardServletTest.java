package ma.upf.medicare.dashboard.web;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.annotation.ServletSecurity;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Set;
import ma.upf.medicare.dashboard.model.ConsultationsIndicatorDto;
import ma.upf.medicare.dashboard.model.DashboardPeriod;
import ma.upf.medicare.dashboard.model.DashboardSnapshotDto;
import ma.upf.medicare.dashboard.model.DiagnosticsTopIndicatorDto;
import ma.upf.medicare.dashboard.model.OccupancyIndicatorDto;
import ma.upf.medicare.dashboard.model.RevenueIndicatorDto;
import ma.upf.medicare.dashboard.model.StockOutIndicatorDto;
import ma.upf.medicare.dashboard.service.DashboardCacheService;
import org.junit.jupiter.api.Test;

class DashboardServletTest {

    @Test
    void restrictsDashboardServletToAuthorizedRoles() {
        ServletSecurity security = DashboardServlet.class.getAnnotation(ServletSecurity.class);
        assertNotNull(security);
        assertArrayEquals(new String[]{"ADMIN", "MEDECIN", "COMPTABLE", "PHARMACIEN"}, security.value().rolesAllowed());
    }

    @Test
    void forwardsSnapshotToDashboardJspForAuthorizedAdmin() throws Exception {
        DashboardCacheService cache = mock(DashboardCacheService.class);
        DashboardServlet servlet = new DashboardServlet(cache);

        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpServletResponse resp = mock(HttpServletResponse.class);
        RequestDispatcher dispatcher = mock(RequestDispatcher.class);

        DashboardPeriod period = DashboardPeriod.last30Days(LocalDate.now());
        DashboardSnapshotDto snapshot = new DashboardSnapshotDto(
                period, Instant.now(),
                OccupancyIndicatorDto.unavailable("dashboard.status.unavailable_entity"),
                ConsultationsIndicatorDto.unavailable("dashboard.status.unavailable_entity"),
                RevenueIndicatorDto.unavailable("dashboard.status.unavailable_service"),
                DiagnosticsTopIndicatorDto.unavailable("dashboard.status.unavailable_entity"),
                StockOutIndicatorDto.unavailable("dashboard.status.unavailable_service"));

        when(req.getUserPrincipal()).thenReturn(() -> "admin1");
        when(req.isUserInRole("ADMIN")).thenReturn(true);
        when(cache.getDashboard(any(DashboardPeriod.class), eq(false), eq(Set.of("ADMIN")))).thenReturn(snapshot);
        when(cache.getTtl()).thenReturn(Duration.ofSeconds(300));
        when(req.getRequestDispatcher(DashboardServlet.VIEW_PATH)).thenReturn(dispatcher);

        servlet.doGet(req, resp);

        verify(req).setAttribute("snapshot", snapshot);
        verify(dispatcher).forward(req, resp);
    }

    @Test
    void returnsForbiddenWhenUnauthorizedRoleRequestsDashboard() throws Exception {
        DashboardCacheService cache = mock(DashboardCacheService.class);
        DashboardServlet servlet = new DashboardServlet(cache);

        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpServletResponse resp = mock(HttpServletResponse.class);

        when(req.getUserPrincipal()).thenReturn(() -> "patient1");
        when(req.isUserInRole("PATIENT")).thenReturn(true);

        servlet.doGet(req, resp);

        verify(resp).sendError(HttpServletResponse.SC_FORBIDDEN, "Accès refusé au tableau de bord");
    }
}
