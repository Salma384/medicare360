package ma.upf.medicare.web;

import jakarta.ejb.EJB;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.HttpConstraint;
import jakarta.servlet.annotation.ServletSecurity;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import ma.upf.medicare.audit.AuditService;
import ma.upf.medicare.audit.JournalAudit;

@WebServlet({"/admin/audit", "/admin/audit/export"})
@ServletSecurity(@HttpConstraint(rolesAllowed = "ADMIN"))
public class AuditServlet extends HttpServlet {
    @EJB
    private AuditService service;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        if (req.getServletPath().endsWith("/export")) {
            exporter(resp);
            return;
        }
        int page = 0;
        String valeur = req.getParameter("page");
        if (valeur != null && valeur.matches("\\d{1,6}")) {
            page = Integer.parseInt(valeur);
        }
        req.setAttribute("page", page);
        req.setAttribute("lignes", service.lister(page, 20));
        req.getRequestDispatcher("/WEB-INF/views/audit.jsp").forward(req, resp);
    }

    private void exporter(HttpServletResponse resp) throws IOException {
        resp.setContentType("text/csv;charset=UTF-8");
        resp.setHeader("Content-Disposition", "attachment; filename=journal-audit.csv");
        var sortie = resp.getWriter();
        sortie.write('\uFEFF');
        sortie.println("date;utilisateur;action;entite;identifiant;ip");
        for (JournalAudit j : service.tout()) {
            sortie.println(Stream.of(String.valueOf(j.getDateAction()), j.getUtilisateur(),
                    j.getAction(), j.getEntite(), j.getEntiteId(), j.getAdresseIp())
                    .map(AuditServlet::cellule).collect(Collectors.joining(";")));
        }
    }

    private static String cellule(String texte) {
        if (texte == null) {
            return "";
        }
        String sur = texte.matches("(?s)^[=+\\-@].*") ? "'" + texte : texte;
        return "\"" + sur.replace("\"", "\"\"") + "\"";
    }
}
