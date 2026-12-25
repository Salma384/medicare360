package ma.upf.medicare.web.listener;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletContextEvent;
import org.junit.jupiter.api.Test;

class AppLifecycleListenerTest {

    @Test
    void setsAndReadsApplicationMetadataOnLifecycle() {
        AppLifecycleListener listener = new AppLifecycleListener();
        ServletContext context = mock(ServletContext.class);
        ServletContextEvent event = new ServletContextEvent(context);

        listener.contextInitialized(event);

        verify(context).setAttribute(AppLifecycleListener.ATTR_APP_NAME, "MediCare 360");
        verify(context).setAttribute(eq(AppLifecycleListener.ATTR_APP_STARTED_AT), anyString());

        when(context.getAttribute(AppLifecycleListener.ATTR_APP_NAME)).thenReturn("MediCare 360");
        listener.contextDestroyed(event);
        verify(context).getAttribute(AppLifecycleListener.ATTR_APP_NAME);
    }
}
