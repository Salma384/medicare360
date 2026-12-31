package ma.upf.medicare.discovery;

import com.netflix.appinfo.ApplicationInfoManager;
import com.netflix.appinfo.InstanceInfo;
import com.netflix.discovery.DiscoveryClient;
import com.netflix.discovery.EurekaClient;
import com.netflix.discovery.shared.Application;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.cloud.commons.util.InetUtils;
import org.springframework.cloud.commons.util.InetUtilsProperties;
import org.springframework.cloud.netflix.eureka.EurekaClientConfigBean;
import org.springframework.cloud.netflix.eureka.EurekaInstanceConfigBean;
import org.springframework.cloud.netflix.eureka.InstanceInfoFactory;
import org.springframework.cloud.netflix.eureka.TimeoutProperties;
import org.springframework.cloud.netflix.eureka.http.DefaultEurekaClientHttpRequestFactorySupplier;
import org.springframework.cloud.netflix.eureka.http.RestClientDiscoveryClientOptionalArgs;
import org.springframework.cloud.netflix.eureka.http.RestClientTransportClientFactories;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(
        classes = DiscoveryServerApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "eureka.server.wait-time-in-ms-when-sync-empty=0",
                "eureka.server.response-cache-update-interval-ms=500",
                "eureka.server.enable-self-preservation=false"
        }
)
class DiscoveryServerIntegrationIT {

    @LocalServerPort
    private int serverPort;

    private final RestTemplate restTemplate = new RestTemplate();

    @Test
    void eurekaServerShouldExposeHealthDashboardAndRegisterAndDiscoverRealClient() throws InterruptedException {
        String baseUrl = "http://localhost:" + serverPort;

        // 1. Actuator Health HTTP 200 & UP
        ResponseEntity<String> healthResponse = restTemplate.getForEntity(baseUrl + "/actuator/health", String.class);
        assertThat(healthResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(healthResponse.getBody()).contains("\"status\":\"UP\"");

        // 2. Eureka Dashboard HTTP 200
        ResponseEntity<String> dashboardResponse = restTemplate.getForEntity(baseUrl + "/", String.class);
        assertThat(dashboardResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(dashboardResponse.getBody()).contains("Eureka");

        // 3. /eureka/apps HTTP 200
        HttpHeaders headers = new HttpHeaders();
        headers.setAccept(List.of(MediaType.APPLICATION_JSON));
        ResponseEntity<String> appsResponse = restTemplate.exchange(
                baseUrl + "/eureka/apps", HttpMethod.GET, new HttpEntity<>(headers), String.class);
        assertThat(appsResponse.getStatusCode()).isEqualTo(HttpStatus.OK);

        // 4. Start a real isolated Spring Cloud Eureka Client registering against this server
        String clientServiceId = "pharmacy-service-it";
        int clientPort = 18080;

        EurekaInstanceConfigBean instanceConfig = new EurekaInstanceConfigBean(new InetUtils(new InetUtilsProperties()));
        instanceConfig.setAppname(clientServiceId);
        instanceConfig.setInstanceId("localhost:" + clientServiceId + ":" + clientPort);
        instanceConfig.setHostname("localhost");
        instanceConfig.setIpAddress("127.0.0.1");
        instanceConfig.setNonSecurePort(clientPort);
        instanceConfig.setLeaseRenewalIntervalInSeconds(1);

        InstanceInfo instanceInfo = new InstanceInfoFactory().create(instanceConfig);
        ApplicationInfoManager appInfoManager = new ApplicationInfoManager(instanceConfig, instanceInfo);
        appInfoManager.setInstanceStatus(InstanceInfo.InstanceStatus.UP);

        EurekaClientConfigBean clientConfig = new EurekaClientConfigBean();
        clientConfig.setServiceUrl(java.util.Map.of(
                EurekaClientConfigBean.DEFAULT_ZONE, baseUrl + "/eureka/"));
        clientConfig.setRegistryFetchIntervalSeconds(1);
        clientConfig.setInstanceInfoReplicationIntervalSeconds(1);
        clientConfig.setInitialInstanceInfoReplicationIntervalSeconds(0);

        EurekaClient eurekaClient = new DiscoveryClient(
                appInfoManager,
                clientConfig,
                new RestClientTransportClientFactories(
                        new RestClientDiscoveryClientOptionalArgs(
                                new DefaultEurekaClientHttpRequestFactorySupplier(new TimeoutProperties(), Set.of()),
                                RestClient::builder)));
        try {
            // 5. Wait for registration & discovery
            Application discovered = awaitApplication(eurekaClient, clientServiceId.toUpperCase(), Duration.ofSeconds(20));
            assertThat(discovered).isNotNull();
            assertThat(discovered.getInstances()).isNotEmpty();

            InstanceInfo registered = discovered.getInstances().get(0);
            assertThat(registered.getAppName()).isEqualToIgnoringCase(clientServiceId);
            assertThat(registered.getHostName()).isEqualTo("localhost");
            assertThat(registered.getPort()).isEqualTo(clientPort);
            assertThat(registered.getStatus()).isEqualTo(InstanceInfo.InstanceStatus.UP);

            // 6. Verify /eureka/apps contains the registered service
            ResponseEntity<String> appsAfterRegister = restTemplate.exchange(
                    baseUrl + "/eureka/apps", HttpMethod.GET, new HttpEntity<>(headers), String.class);
            assertThat(appsAfterRegister.getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(appsAfterRegister.getBody()).containsIgnoringCase(clientServiceId);

            // 7. Non-existent service returns null
            assertThat(eurekaClient.getApplication("NON-EXISTENT-SERVICE")).isNull();
        } finally {
            // 8. Clean deregistration
            eurekaClient.shutdown();
        }

        awaitDeregistration(baseUrl + "/eureka/apps", headers, clientServiceId, Duration.ofSeconds(15));
    }

    private Application awaitApplication(EurekaClient client, String appName, Duration timeout)
            throws InterruptedException {
        long deadline = System.currentTimeMillis() + timeout.toMillis();
        while (System.currentTimeMillis() < deadline) {
            Application app = client.getApplication(appName);
            if (app != null && !app.getInstances().isEmpty()) {
                return app;
            }
            Thread.sleep(500);
        }
        return client.getApplication(appName);
    }

    private void awaitDeregistration(String url, HttpHeaders headers, String serviceId, Duration timeout)
            throws InterruptedException {
        long deadline = System.currentTimeMillis() + timeout.toMillis();
        while (System.currentTimeMillis() < deadline) {
            ResponseEntity<String> resp = restTemplate.exchange(
                    url, HttpMethod.GET, new HttpEntity<>(headers), String.class);
            if (resp.getBody() == null || !resp.getBody().toUpperCase().contains(serviceId.toUpperCase())) {
                return;
            }
            Thread.sleep(500);
        }
        ResponseEntity<String> finalResp = restTemplate.exchange(
                url, HttpMethod.GET, new HttpEntity<>(headers), String.class);
        assertThat(finalResp.getBody()).doesNotContainIgnoringCase(serviceId);
    }
}
