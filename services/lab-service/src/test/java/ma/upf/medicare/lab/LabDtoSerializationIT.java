package ma.upf.medicare.lab;

import ma.upf.medicare.lab.entity.DemandeAnalyse;
import ma.upf.medicare.lab.service.AnalyseService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.annotation.DirtiesContext;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = {
        "spring.jpa.open-in-view=false",
        "lab.outbox.enabled=false"
    }
)
@Testcontainers(disabledWithoutDocker = true)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class LabDtoSerializationIT {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    @LocalServerPort
    private int port;

    @Autowired
    private AnalyseService analyseService;

    @Test
    void endpointsRest_serialisentDtosSansLazyInitializationException() throws Exception {
        String ref1 = "DTO-IT-1-" + UUID.randomUUID();
        String ref2 = "DTO-IT-2-" + UUID.randomUUID();
        DemandeAnalyse d1 = analyseService.recevoirDemande(ref1, "PAT-DTO-1", "MED-DTO-1", "CONS-1");
        DemandeAnalyse d2 = analyseService.recevoirDemande(ref2, "PAT-DTO-1", "MED-DTO-1", "CONS-2");

        analyseService.prelever(d2.getId());
        analyseService.demarrerAnalyse(d2.getId());
        analyseService.saisirResultat(
            d2.getId(), "POTASSIUM", new BigDecimal("6.8"), "mmol/L",
            new BigDecimal("3.5"), new BigDecimal("5.0"),
            new BigDecimal("2.5"), new BigDecimal("6.0"), "Critique");
        analyseService.valider(d2.getId());

        HttpClient http = HttpClient.newHttpClient();
        String base = "http://127.0.0.1:" + port + "/api/v1/analyses";

        // 1. GET /api/v1/analyses (sans et avec résultats)
        HttpResponse<String> listResp = http.send(
            HttpRequest.newBuilder(URI.create(base + "?page=0&size=10")).GET().build(),
            HttpResponse.BodyHandlers.ofString());
        assertThat(listResp.statusCode()).isEqualTo(200);
        assertThat(listResp.body()).contains(ref1).contains(ref2).contains("POTASSIUM").contains("CRITIQUE_HAUT");

        // 2. GET /api/v1/analyses/{id}
        HttpResponse<String> oneResp = http.send(
            HttpRequest.newBuilder(URI.create(base + "/" + d2.getId())).GET().build(),
            HttpResponse.BodyHandlers.ofString());
        assertThat(oneResp.statusCode()).isEqualTo(200);
        assertThat(oneResp.body()).contains(ref2).contains("MED-DTO-1");

        // 3. GET /api/v1/analyses/patient/{referencePatient}
        HttpResponse<String> patResp = http.send(
            HttpRequest.newBuilder(URI.create(base + "/patient/PAT-DTO-1")).GET().build(),
            HttpResponse.BodyHandlers.ofString());
        assertThat(patResp.statusCode()).isEqualTo(200);
        assertThat(patResp.body()).contains(ref1).contains(ref2);

        // 4. GET /api/v1/analyses/{id}/resultats
        HttpResponse<String> resResp = http.send(
            HttpRequest.newBuilder(URI.create(base + "/" + d2.getId() + "/resultats")).GET().build(),
            HttpResponse.BodyHandlers.ofString());
        assertThat(resResp.statusCode()).isEqualTo(200);
        assertThat(resResp.body()).contains("POTASSIUM").contains("CRITIQUE_HAUT");

        // 5. POST /{id}/transmettre
        HttpResponse<String> transResp = http.send(
            HttpRequest.newBuilder(URI.create(base + "/" + d2.getId() + "/transmettre"))
                .POST(HttpRequest.BodyPublishers.noBody()).build(),
            HttpResponse.BodyHandlers.ofString());
        assertThat(transResp.statusCode()).isEqualTo(200);
        assertThat(transResp.body()).contains("TRANSMISE");
    }
}
