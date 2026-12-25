package ma.upf.medicare.web.filter;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;

class EncodingFilterTest {

    @Test
    void setsUtf8WhenRequestEncodingIsNull() throws Exception {
        EncodingFilter filter = new EncodingFilter();
        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpServletResponse resp = mock(HttpServletResponse.class);
        FilterChain chain = mock(FilterChain.class);

        when(req.getCharacterEncoding()).thenReturn(null);

        filter.doFilter(req, resp, chain);

        verify(req).setCharacterEncoding("UTF-8");
        verify(resp).setCharacterEncoding("UTF-8");
        verify(chain).doFilter(req, resp);
    }

    @Test
    void preservesExistingRequestEncoding() throws Exception {
        EncodingFilter filter = new EncodingFilter();
        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpServletResponse resp = mock(HttpServletResponse.class);
        FilterChain chain = mock(FilterChain.class);

        when(req.getCharacterEncoding()).thenReturn("UTF-8");

        filter.doFilter(req, resp, chain);

        verify(req, never()).setCharacterEncoding("UTF-8");
        verify(resp).setCharacterEncoding("UTF-8");
        verify(chain).doFilter(req, resp);
    }
}
