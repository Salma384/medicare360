package ma.upf.medicare.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.gateway.route.RouteLocator;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class GatewayApplicationTests {

    @Autowired
    private RouteLocator routeLocator;

    @Test
    void routesSontConfigureesPourLesQuatreMicroservices() {
        var ids = routeLocator.getRoutes().map(r -> r.getId()).collectList().block();
        assertNotNull(ids);
        assertTrue(ids.contains("pharmacy-service"));
        assertTrue(ids.contains("lab-service"));
        assertTrue(ids.contains("billing-service"));
        assertTrue(ids.contains("notification-service"));
    }
}
