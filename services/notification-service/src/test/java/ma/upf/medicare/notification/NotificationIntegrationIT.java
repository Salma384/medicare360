package ma.upf.medicare.notification;

import ma.upf.medicare.notification.document.Notification;
import ma.upf.medicare.notification.messaging.NotificationListener.NotificationEvent;
import ma.upf.medicare.notification.repository.NotificationRepository;
import ma.upf.medicare.notification.service.EmailNotificationService;
import ma.upf.medicare.notification.service.NotificationService;
import ma.upf.medicare.notification.service.SmsSimulationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.data.domain.PageRequest;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class NotificationIntegrationIT {

    @Container
    @ServiceConnection
    static final MongoDBContainer MONGO = new MongoDBContainer("mongo:7.0");

    @Container
    static final GenericContainer<?> ARTEMIS = new GenericContainer<>("apache/activemq-artemis:latest-alpine")
        .withEnv("ARTEMIS_USER", "admin")
        .withEnv("ARTEMIS_PASSWORD", "admin")
        .withExposedPorts(61616)
        .waitingFor(Wait.forLogMessage(".*AMQ221007.*", 1).withStartupTimeout(Duration.ofSeconds(60)));

    @Container
    static final GenericContainer<?> MAILHOG = new GenericContainer<>("mailhog/mailhog:latest")
        .withExposedPorts(1025, 8025)
        .waitingFor(Wait.forListeningPort().withStartupTimeout(Duration.ofSeconds(30)));

    @DynamicPropertySource
    static void dynamicProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.artemis.broker-url",
            () -> "tcp://" + ARTEMIS.getHost() + ":" + ARTEMIS.getMappedPort(61616));
        registry.add("spring.artemis.user", () -> "admin");
        registry.add("spring.artemis.password", () -> "admin");
        registry.add("spring.mail.host", MAILHOG::getHost);
        registry.add("spring.mail.port", () -> MAILHOG.getMappedPort(1025));
    }

    @org.springframework.boot.test.context.TestConfiguration
    static class TestRecipientConfig {
        @org.springframework.context.annotation.Bean
        ma.upf.medicare.notification.service.RecipientEmailResolver recipientEmailResolver() {
            return id -> id + "@medicare360.test";
        }
    }

    @Autowired
    private JmsTemplate jmsTemplate;

    @Autowired
    private NotificationRepository repository;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private EmailNotificationService emailService;

    @Autowired
    private SmsSimulationService smsService;

    @Test
    void f25_f26_f27_rm05_jmsMongoMailHogSmsEtHistorique() throws Exception {
        String eventId = "EVT-IT-" + UUID.randomUUID();
        NotificationEvent event = new NotificationEvent(
            eventId, "ResultatCritiqueDetecte", "MED-IT-1", "Potassium critique 6.8 mmol/L");

        long startMs = System.currentTimeMillis();
        jmsTemplate.setPubSubDomain(true);
        jmsTemplate.convertAndSend("medicare.events", event);
        // Rejeu idempotent
        jmsTemplate.setPubSubDomain(true);
        jmsTemplate.convertAndSend("medicare.events", event);

        Notification saved = null;
        for (int i = 0; i < 30; i++) {
            saved = repository.findByEventId(eventId).orElse(null);
            if (saved != null) {
                break;
            }
            Thread.sleep(200);
        }
        assertThat(saved).isNotNull();
        assertThat(saved.isLue()).isFalse();
        assertThat(repository.findAll().stream()
            .filter(n -> eventId.equals(n.getEventId())).count()).isEqualTo(1L);

        // Envoi email réel vers MailHog et vérification via API MailHog
        emailService.envoyerEmail("med-it-1@medicare360.test", "Alerte Critique RM-05", saved.getMessage());
        long elapsedMs = System.currentTimeMillis() - startMs;
        assertThat(elapsedMs).isLessThan(60_000L);

        HttpClient http = HttpClient.newHttpClient();
        String mailhogUrl = "http://" + MAILHOG.getHost() + ":" + MAILHOG.getMappedPort(8025) + "/api/v2/messages";
        HttpResponse<String> mailResp = http.send(
            HttpRequest.newBuilder(URI.create(mailhogUrl)).GET().build(),
            HttpResponse.BodyHandlers.ofString());
        assertThat(mailResp.statusCode()).isEqualTo(200);
        assertThat(mailResp.body()).contains("med-it-1@medicare360.test").contains("Alerte Critique RM-05");

        // SMS simulé
        String smsRef = smsService.envoyerSmsSimule("+212600000001", "Alerte critique patient");
        assertThat(smsRef).startsWith("SMS-SIM-");

        // Historique F-27 + isolation + marquage lu
        assertThat(notificationService.compterNonLues("MED-IT-1")).isGreaterThanOrEqualTo(1L);
        assertThat(notificationService.listerPourUtilisateur("AUTRE-USER", PageRequest.of(0, 10)).getContent())
            .isEmpty();

        Notification lue = notificationService.marquerLue(saved.getId(), "MED-IT-1");
        assertThat(lue.isLue()).isTrue();
    }
}
