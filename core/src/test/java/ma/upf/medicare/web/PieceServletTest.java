package ma.upf.medicare.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.List;
import ma.upf.medicare.piece.PieceException;
import ma.upf.medicare.piece.PieceJointe;
import ma.upf.medicare.piece.PieceService;
import ma.upf.medicare.security.AccesRefuseException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PieceServletTest {
    private final PieceServlet servlet = new PieceServlet();
    private final HttpServletRequest req = mock(HttpServletRequest.class);
    private final HttpServletResponse resp = mock(HttpServletResponse.class);

    @BeforeEach
    void preparer() {
        servlet.pieces = mock(PieceService.class);
        when(req.getPathInfo()).thenReturn("/1");
    }

    @Test
    void afficheLaListe() throws ServletException, IOException {
        RequestDispatcher vue = mock(RequestDispatcher.class);
        when(req.getRequestDispatcher("/WEB-INF/views/pieces.jsp")).thenReturn(vue);
        when(servlet.pieces.lister(1L)).thenReturn(List.of());

        servlet.doGet(req, resp);

        verify(vue).forward(req, resp);
    }

    @Test
    void gereLesErreursDeLecture() throws IOException {
        when(req.getParameter("piece")).thenReturn("5");
        when(servlet.pieces.trouver(1L, 5L))
                .thenThrow(new AccesRefuseException())
                .thenThrow(new PieceException("absente"));

        servlet.doGet(req, resp);
        servlet.doGet(req, resp);

        verify(resp).sendError(HttpServletResponse.SC_FORBIDDEN);
        verify(resp).sendError(HttpServletResponse.SC_NOT_FOUND);
    }

    @Test
    void signaleUnFichierIllisible() throws IOException {
        PieceJointe piece = mock(PieceJointe.class);
        when(piece.getTypeMime()).thenReturn("application/pdf");
        when(piece.getNomStocke()).thenReturn("fichier-absent");
        when(req.getParameter("piece")).thenReturn("5");
        when(servlet.pieces.trouver(1L, 5L)).thenReturn(piece);

        when(resp.getOutputStream()).thenReturn(mock(jakarta.servlet.ServletOutputStream.class));
        servlet.doGet(req, resp);

        verify(resp).setContentType("application/pdf");
        verify(resp).sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
    }

    @Test
    void envoieUnFichierPuisRedirige() throws ServletException, IOException {
        Part fichier = mock(Part.class);
        when(fichier.getSubmittedFileName()).thenReturn("a.pdf");
        when(fichier.getInputStream()).thenReturn(new ByteArrayInputStream(new byte[] {1}));
        when(req.getPart("fichier")).thenReturn(fichier);
        when(req.getRequestURI()).thenReturn("/medicare/pieces/1");

        servlet.doPost(req, resp);

        verify(servlet.pieces).ajouter(eq(1L), eq("a.pdf"), any());
        verify(resp).sendRedirect("/medicare/pieces/1");
    }

    @Test
    void gereLesErreursDenvoi() throws ServletException, IOException {
        when(req.getPart("fichier"))
                .thenThrow(new IllegalStateException())
                .thenThrow(new ServletException())
                .thenThrow(new AccesRefuseException());

        servlet.doPost(req, resp);
        servlet.doPost(req, resp);
        servlet.doPost(req, resp);

        verify(resp).sendError(HttpServletResponse.SC_BAD_REQUEST);
        verify(resp).sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        verify(resp).sendError(HttpServletResponse.SC_FORBIDDEN);
    }
}
