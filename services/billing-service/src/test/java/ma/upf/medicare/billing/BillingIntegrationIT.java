package ma.upf.medicare.billing;

import jakarta.jws.WebMethod;
import jakarta.jws.WebParam;
import jakarta.jws.WebService;
import jakarta.xml.ws.Endpoint;
import ma.upf.medicare.billing.entity.Facture;
import ma.upf.medicare.billing.enums.StatutFacture;
import ma.upf.medicare.billing.integration.SoapMutuelleClient.RemboursementResultat;
import ma.upf.medicare.billing.messaging.FacturationListener.FacturationEvent;
import ma.upf.medicare.billing.repository.FactureRepository;
import ma.upf.medicare.billing.scheduler.MutuelleRetryScheduler;
import ma.upf.medicare.billing.service.FacturePdfService;
import ma.upf.medicare.billing.service.FactureService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(properties = {
    "billing.mutuelle.endpoint-url=http://127.0.0.1:18087/ws/mutuelle"
})
@Testcontainers(disabledWithoutDocker = true)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class BillingIntegrationIT {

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
    private FactureRepository factureRepository;

    @Autowired
    private FactureService factureService;

    @Autowired
    private FacturePdfService pdfService;

    @Autowired
    private MutuelleRetryScheduler retryScheduler;

    @Test
    void f22_f23_f24_rm03_jmsSoapPanneReprisePdfEtPaiement() throws Exception {
        String soapUrl = "http://127.0.0.1:18087/ws/mutuelle";
        String refOp = "OP-IT-" + UUID.randomUUID();
        FacturationEvent event = new FacturationEvent(
            UUID.randomUUID().toString(), "CONSULTATION_CLOTUREE", refOp, "PAT-IT-1", "PREMIUM", new BigDecimal("1000.00"));

        // 1. Panne SOAP : publication JMS -> facture créée en EN_ATTENTE_MUTUELLE
        jmsTemplate.setPubSubDomain(true);
        try {
            jmsTemplate.convertAndSend("medicare.events", event);
        } finally {
            jmsTemplate.setPubSubDomain(false);
        }
        // Rejeu idempotent
        jmsTemplate.setPubSubDomain(true);
        try {
            jmsTemplate.convertAndSend("medicare.events", event);
        } finally {
            jmsTemplate.setPubSubDomain(false);
        }

        Facture facture = null;
        for (int i = 0; i < 30; i++) {
            facture = factureRepository.findByReferenceOperation(refOp).orElse(null);
            if (facture != null) {
                break;
            }
            Thread.sleep(200);
        }

        assertThat(facture).isNotNull();
        assertThat(facture.getStatut()).isEqualTo(StatutFacture.EN_ATTENTE_MUTUELLE);
        assertThat(factureRepository.findAll().stream()
            .filter(f -> refOp.equals(f.getReferenceOperation())).count()).isEqualTo(1L);

        // 2. Rétablissement SOAP JAX-WS réel + retry scheduler
        Endpoint endpoint = Endpoint.publish(soapUrl, new TestMutuelleEndpoint());
        try {
            retryScheduler.recalculerFacturesEnAttente();
            Facture regularisee = factureRepository.findById(facture.getId()).orElseThrow();
            assertThat(regularisee.getPartMutuelle()).isEqualByComparingTo("800.00");
            assertThat(regularisee.getPartPatient()).isEqualByComparingTo("200.00");
            assertThat(regularisee.getStatut()).isEqualTo(StatutFacture.EMISE);

            // 3. Génération PDF OpenPDF
            byte[] pdf = pdfService.genererPdf(regularisee);
            assertThat(pdf).isNotEmpty();
            assertThat(new String(pdf, 0, 4)).isEqualTo("%PDF");

            // 4. Paiement complet + refus surpaiement
            Facture payee = factureService.enregistrerPaiement(
                regularisee.getId(), new BigDecimal("200.00"));
            assertThat(payee.getStatut()).isEqualTo(StatutFacture.PAYEE);

            assertThatThrownBy(() -> factureService.enregistrerPaiement(
                payee.getId(), new BigDecimal("10.00")))
                .isInstanceOf(IllegalArgumentException.class);
        } finally {
            endpoint.stop();
        }
    }

    @WebService(
        targetNamespace = "http://mutuelle.medicare.upf.ma/",
        serviceName = "MutuelleSoapServiceImplService",
        portName = "MutuelleSoapServiceImplPort",
        endpointInterface = "ma.upf.medicare.billing.integration.SoapMutuelleClient$MutuellePortType"
    )
    public static class TestMutuelleEndpoint {
        @WebMethod
        public RemboursementResultat calculerRemboursement(
                @WebParam(name = "referencePatient") String referencePatient,
                @WebParam(name = "regime") String regime,
                @WebParam(name = "montantPrestation") BigDecimal montantPrestation,
                @WebParam(name = "referenceOperation") String referenceOperation) {
            RemboursementResultat res = new RemboursementResultat();
            res.eligible = true;
            res.tauxApplique = new BigDecimal("0.80");
            res.plafondAnnuel = new BigDecimal("5000.00");
            res.plafondRestant = new BigDecimal("4200.00");
            res.partMutuelle = new BigDecimal("800.00");
            res.partPatient = new BigDecimal("200.00");
            res.referencePriseEnCharge = "PEC-IT-1";
            return res;
        }
    }
}
