package ma.upf.medicare.lab;

import jakarta.jms.Message;
import jakarta.jms.TextMessage;
import ma.upf.medicare.lab.entity.DemandeAnalyse;
import ma.upf.medicare.lab.entity.OutboxEvent;
import ma.upf.medicare.lab.entity.ResultatAnalyse;
import ma.upf.medicare.lab.enums.NiveauResultat;
import ma.upf.medicare.lab.enums.StatutAnalyse;
import ma.upf.medicare.lab.enums.StatutOutbox;
import ma.upf.medicare.lab.messaging.DemandeAnalyseListener.DemandeAnalyseEvent;
import ma.upf.medicare.lab.repository.DemandeAnalyseRepository;
import ma.upf.medicare.lab.repository.OutboxEventRepository;
import ma.upf.medicare.lab.scheduler.LabOutboxPublisher;
import ma.upf.medicare.lab.service.AnalyseService;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(properties = {
    "lab.outbox.fixed-delay=500"
})
@Testcontainers(disabledWithoutDocker = true)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class LabIntegrationIT {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    @Container
    static final GenericContainer<?> ARTEMIS = new GenericContainer<>("apache/activemq-artemis:latest-alpine")
        .withEnv("ARTEMIS_USER", "admin")
        .withEnv("ARTEMIS_PASSWORD", "admin")
        .withExposedPorts(61616)
        .waitingFor(Wait.forLogMessage(".*AMQ221007.*", 1).withStartupTimeout(Duration.ofSeconds(60)));

    @DynamicPropertySource
    static void artemisProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.artemis.broker-url",
            () -> "tcp://" + ARTEMIS.getHost() + ":" + ARTEMIS.getMappedPort(61616));
        registry.add("spring.artemis.user", () -> "admin");
        registry.add("spring.artemis.password", () -> "admin");
    }

    @Autowired
    private JmsTemplate jmsTemplate;

    @Autowired
    private DemandeAnalyseRepository demandeRepository;

    @Autowired
    private OutboxEventRepository outboxRepository;

    @Autowired
    private AnalyseService analyseService;

    @Test
    void f19_receptionJmsEtIdempotenceAvecPostgreSqlEtArtemisReels() throws Exception {
        String ref = "DEM-IT-" + UUID.randomUUID();
        DemandeAnalyseEvent event = new DemandeAnalyseEvent(
            UUID.randomUUID().toString(), ref, "PAT-IT-1", "MED-IT-1", "CONS-IT-1");

        jmsTemplate.convertAndSend("lab.demandes", event);
        // Rejeu du même message pour vérifier l'idempotence F-19
        jmsTemplate.convertAndSend("lab.demandes", event);

        DemandeAnalyse saved = null;
        for (int i = 0; i < 30; i++) {
            saved = demandeRepository.findByReferenceDemande(ref).orElse(null);
            if (saved != null) {
                break;
            }
            Thread.sleep(200);
        }

        assertThat(saved).isNotNull();
        assertThat(saved.getStatut()).isEqualTo(StatutAnalyse.DEMANDEE);
        assertThat(saved.getReferencePatient()).isEqualTo("PAT-IT-1");
        assertThat(demandeRepository.findAll().stream()
            .filter(d -> ref.equals(d.getReferenceDemande())).count()).isEqualTo(1L);
    }

    @Test
    void f20_f21_rm05_cycleCompletResultatCritiqueOutboxEtPublicationJms() throws Exception {
        String ref = "DEM-RM05-" + UUID.randomUUID();
        DemandeAnalyse demande = analyseService.recevoirDemande(ref, "PAT-RM05", "MED-RM05", "CONS-RM05");

        // Transitions F-20
        demande = analyseService.prelever(demande.getId());
        assertThat(demande.getStatut()).isEqualTo(StatutAnalyse.PRELEVEE);

        // Transition interdite : valider avant EN_ANALYSE
        Long demandeId = demande.getId();
        assertThatThrownBy(() -> analyseService.valider(demandeId))
            .isInstanceOf(IllegalStateException.class);

        demande = analyseService.demarrerAnalyse(demande.getId());
        assertThat(demande.getStatut()).isEqualTo(StatutAnalyse.EN_ANALYSE);

        // Saisie résultat critique F-21
        ResultatAnalyse res = analyseService.saisirResultat(
            demande.getId(), "POTASSIUM", new BigDecimal("6.8"), "mmol/L",
            new BigDecimal("3.5"), new BigDecimal("5.0"),
            new BigDecimal("2.5"), new BigDecimal("6.0"), "Hyperkaliémie critique");
        assertThat(res.getNiveau()).isEqualTo(NiveauResultat.CRITIQUE_HAUT);

        long startMs = System.currentTimeMillis();
        demande = analyseService.valider(demande.getId());
        assertThat(demande.getStatut()).isEqualTo(StatutAnalyse.VALIDEE);

        // Vérification Outbox transactionnelle
        List<OutboxEvent> outboxEvents = outboxRepository.findByStatutOrderByDateCreationAscIdAsc(
            StatutOutbox.EN_ATTENTE, org.springframework.data.domain.PageRequest.of(0, 10));
        assertThat(outboxEvents).isNotEmpty();

        String destination = outboxEvents.get(0).getDestination();
        // Attente publication JMS réelle par LabOutboxPublisher -> Artemis
        jmsTemplate.setReceiveTimeout(5000);
        boolean isTopic = "medicare.events".equals(destination);
        jmsTemplate.setPubSubDomain(isTopic);
        Message received;
        try {
            received = jmsTemplate.receive(destination);
        } finally {
            jmsTemplate.setPubSubDomain(false);
        }
        long elapsedMs = System.currentTimeMillis() - startMs;

        assertThat(received).isInstanceOf(TextMessage.class);
        String body = ((TextMessage) received).getText();
        assertThat(body).contains(ref).contains("MED-RM05").contains("POTASSIUM");
        assertThat(elapsedMs).isLessThan(60_000L);

        // Transition finale F-20
        demande = analyseService.marquerTransmise(demande.getId());
        assertThat(demande.getStatut()).isEqualTo(StatutAnalyse.TRANSMISE);
    }
}
