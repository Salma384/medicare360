package ma.upf.medicare.dashboard.web;

import org.junit.jupiter.api.Test;
import jakarta.servlet.http.HttpServletRequest;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;

class DashboardFiltersTest {
    @Test void validatesAndPartitions() {
        var req = mock(HttpServletRequest.class);
        when(req.getParameter("clinic")).thenReturn("3");
        when(req.getParameter("service")).thenReturn("Cardio");
        when(req.getParameter("doctor")).thenReturn("9");
        var period = DashboardFilters.parse(req,"m");
        assertEquals(3L, period.clinic());
        assertEquals(9L, period.doctor());
        assertEquals("Cardio", period.service());
        assertNotEquals(period, DashboardFilters.parse(req,"n"));
        when(req.getParameter("start")).thenReturn("2025-02-01");
        assertThrows(IllegalArgumentException.class, () -> DashboardFilters.parse(req,null));
        when(req.getParameter("end")).thenReturn("2025-01-01","2027-01-01","2025-02-30");
        for(int i=0;i<3;i++) assertThrows(RuntimeException.class, () -> DashboardFilters.parse(req,null));
        when(req.getParameter("end")).thenReturn("2025-02-02");
        when(req.getParameterValues("clinic")).thenReturn(new String[]{"1","2"});
        assertThrows(IllegalArgumentException.class, () -> DashboardFilters.parse(req,null));
    }
}
