package ma.upf.medicare.pharmacy.controller;

import ma.upf.medicare.pharmacy.config.OpenApiConfiguration;
import ma.upf.medicare.pharmacy.scheduler.AlerteScheduler;
import ma.upf.medicare.pharmacy.service.AlerteService;
import ma.upf.medicare.pharmacy.service.DelivranceService;
import ma.upf.medicare.pharmacy.service.LotService;
import ma.upf.medicare.pharmacy.service.MedicamentService;
import ma.upf.medicare.pharmacy.service.StockMovementService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.autoconfigure.exclude="
    + "org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration,"
    + "org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration,"
    + "org.springframework.boot.autoconfigure.data.jpa.JpaRepositoriesAutoConfiguration")
@AutoConfigureMockMvc
@Import(OpenApiConfiguration.class)
class OpenApiDocumentationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MedicamentService medicamentService;

    @MockitoBean
    private LotService lotService;

    @MockitoBean
    private StockMovementService stockMovementService;

    @MockitoBean
    private DelivranceService delivranceService;

    @MockitoBean
    private AlerteService alerteService;

    @MockitoBean
    private AlerteScheduler alerteScheduler;

    @MockitoBean
    private ma.upf.medicare.pharmacy.scheduler.OutboxPublisher outboxPublisher;

    @MockitoBean
    private ma.upf.medicare.pharmacy.repository.DelivranceRepository delivranceRepository;

    @MockitoBean
    private ma.upf.medicare.pharmacy.repository.PropositionCommandeRepository propositionCommandeRepository;

    @Test
    void openApiJsonExposeLesOnzeOperationsEtLesMetadonnees() throws Exception {
        mockMvc.perform(get("/v3/api-docs").accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.info.title").value("MediCare360 — Pharmacy API"))
            .andExpect(jsonPath("$.info.version").value("v1"))
            .andExpect(jsonPath("$.paths['/api/v1/medicaments'].post").exists())
            .andExpect(jsonPath("$.paths['/api/v1/medicaments'].get").exists())
            .andExpect(jsonPath("$.paths['/api/v1/medicaments/{id}'].get").exists())
            .andExpect(jsonPath("$.paths['/api/v1/medicaments/code/{code}'].get").exists())
            .andExpect(jsonPath("$.paths['/api/v1/medicaments/{id}'].put").exists())
            .andExpect(jsonPath("$.paths['/api/v1/medicaments/{id}'].delete").exists())
            .andExpect(jsonPath("$.paths['/api/v1/medicaments/{medicamentId}/lots'].post").exists())
            .andExpect(jsonPath("$.paths['/api/v1/medicaments/{medicamentId}/lots'].get").exists())
            .andExpect(jsonPath("$.paths['/api/v1/medicaments/{medicamentId}/lots/{lotId}'].get").exists())
            .andExpect(jsonPath("$.paths['/api/v1/medicaments/{medicamentId}/lots/{lotId}'].put").exists())
            .andExpect(jsonPath("$.paths['/api/v1/medicaments/{medicamentId}/lots/{lotId}'].delete").exists());
    }

    @Test
    void swaggerUiEstServie() throws Exception {
        mockMvc.perform(get("/swagger-ui/index.html"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Swagger UI")));
    }
}
