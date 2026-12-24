package ma.upf.medicare.web;

import jakarta.annotation.Resource;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;
import javax.sql.DataSource;

@WebServlet("/health")
public class HealthServlet extends HttpServlet {
    @Resource(lookup = "java:jboss/datasources/MedicareDS")
    private DataSource dataSource;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        boolean db;
        try (var connection = dataSource.getConnection()) {
            db = connection.isValid(2);
        } catch (SQLException e) {
            db = false;
        }
        resp.setStatus(db ? 200 : 503);
        resp.setContentType("application/json");
        resp.getWriter().write(db ? "{\"status\":\"UP\",\"database\":\"UP\"}"
                : "{\"status\":\"DOWN\",\"database\":\"DOWN\"}");
    }
}
