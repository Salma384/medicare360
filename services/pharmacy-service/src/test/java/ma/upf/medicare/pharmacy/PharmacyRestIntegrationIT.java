package ma.upf.medicare.pharmacy;

import ma.upf.medicare.pharmacy.dto.request.LotRequest;
import ma.upf.medicare.pharmacy.dto.request.MedicamentRequest;
import ma.upf.medicare.pharmacy.dto.response.LotResponse;
import ma.upf.medicare.pharmacy.dto.response.MedicamentResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers(disabledWithoutDocker = true)
class PharmacyRestIntegrationIT {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate http;

    @Test
    void parcoursCatalogueEtLotsAvecPostgreSqlIsolé() {
        String base = "http://localhost:" + port + "/api/v1/medicaments";
        MedicamentRequest medicamentRequest = new MedicamentRequest(
            "IT-REST-" + System.nanoTime(), "Produit IT", "250 mg", "Capsule", new BigDecimal("8.25"), 2);
        ResponseEntity<MedicamentResponse> createdMedicament = http.postForEntity(
            base, medicamentRequest, MedicamentResponse.class);
        assertThat(createdMedicament.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(createdMedicament.getHeaders().getLocation()).isNotNull();
        Long medicamentId = createdMedicament.getBody().id();
        assertThat(http.getForEntity(base + "/" + medicamentId, MedicamentResponse.class).getStatusCode())
            .isEqualTo(HttpStatus.OK);

        String lotsUrl = base + "/" + medicamentId + "/lots";
        LotRequest firstRequest = new LotRequest("IT-BATCH-A-" + System.nanoTime(), LocalDate.now().plusDays(20), 5);
        LotResponse first = http.postForEntity(lotsUrl, firstRequest, LotResponse.class).getBody();
        LotRequest secondRequest = new LotRequest("IT-BATCH-B-" + System.nanoTime(), LocalDate.now().minusDays(1), 3);
        LotResponse second = http.postForEntity(lotsUrl, secondRequest, LotResponse.class).getBody();
        assertThat(first).isNotNull();
        assertThat(second).isNotNull();
        assertThat(http.getForEntity(base + "/" + medicamentId, MedicamentResponse.class).getBody().stockTotal())
            .isEqualTo(8L);

        LotRequest updated = new LotRequest(first.numeroLot(), first.dateExpiration(), 7);
        ResponseEntity<LotResponse> updateResponse = http.exchange(
            lotsUrl + "/" + first.id(), HttpMethod.PUT, new HttpEntity<>(updated), LotResponse.class);
        assertThat(updateResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(http.getForEntity(base + "/" + medicamentId, MedicamentResponse.class).getBody().stockTotal())
            .isEqualTo(10L);

        ResponseEntity<String> duplicate = http.postForEntity(lotsUrl, firstRequest, String.class);
        assertThat(duplicate.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(http.getForEntity(base + "/999999/lots/" + first.id(), String.class).getStatusCode())
            .isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(http.exchange(lotsUrl + "/" + first.id(), HttpMethod.DELETE, null, String.class).getStatusCode())
            .isEqualTo(HttpStatus.CONFLICT);
        assertThat(http.exchange(base + "/" + medicamentId, HttpMethod.DELETE, null, String.class).getStatusCode())
            .isEqualTo(HttpStatus.CONFLICT);

        http.put(lotsUrl + "/" + first.id(), new LotRequest(first.numeroLot(), first.dateExpiration(), 0));
        http.put(lotsUrl + "/" + second.id(), new LotRequest(second.numeroLot(), second.dateExpiration(), 0));
        assertThat(http.exchange(lotsUrl + "/" + first.id(), HttpMethod.DELETE, null, String.class).getStatusCode())
            .isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(http.exchange(lotsUrl + "/" + second.id(), HttpMethod.DELETE, null, String.class).getStatusCode())
            .isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(http.exchange(base + "/" + medicamentId, HttpMethod.DELETE, null, String.class).getStatusCode())
            .isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(http.getForEntity(base + "/" + medicamentId, String.class).getStatusCode())
            .isEqualTo(HttpStatus.NOT_FOUND);
    }
}
