package ma.upf.medicare.web.listener;

import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import java.time.Instant;
import java.util.logging.Logger;

/**
 * Application lifecycle listener for MediCare 360 web core.
 * Initializes application-level metadata at startup and logs clean shutdown.
 */
@WebListener
public class AppLifecycleListener implements ServletContextListener {

    private static final Logger LOGGER = Logger.getLogger(AppLifecycleListener.class.getName());

    public static final String ATTR_APP_NAME = "medicareAppName";
    public static final String ATTR_APP_STARTED_AT = "medicareStartedAt";

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        ServletContext context = sce.getServletContext();
        String startedAt = Instant.now().toString();
        context.setAttribute(ATTR_APP_NAME, "MediCare 360");
        context.setAttribute(ATTR_APP_STARTED_AT, startedAt);
        LOGGER.info(() -> "MediCare 360 web context initialized at " + startedAt);
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        ServletContext context = sce.getServletContext();
        Object appName = context.getAttribute(ATTR_APP_NAME);
        LOGGER.info(() -> "MediCare 360 web context destroyed (" + appName + ")");
    }
}
