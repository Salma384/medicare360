package ma.upf.medicare.pharmacy.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import ma.upf.medicare.pharmacy.dto.request.LotRequest;
import ma.upf.medicare.pharmacy.dto.response.LotResponse;
import ma.upf.medicare.pharmacy.exception.BusinessException;
import ma.upf.medicare.pharmacy.exception.DuplicateResourceException;
import ma.upf.medicare.pharmacy.exception.ResourceNotFoundException;
import ma.upf.medicare.pharmacy.service.LotService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(LotController.class)
class LotControllerTest {

    private static final String BASE_URL = "/api/v1/medicaments/1/lots";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private LotService lotService;

    @MockitoBean
    private ma.upf.medicare.pharmacy.service.StockMovementService stockMovementService;

    @MockitoBean
    private ma.upf.medicare.pharmacy.mapper.MouvementStockMapper mouvementStockMapper;

    private LotRequest validRequest() {
        return new LotRequest("LOT-TEST-001", LocalDate.of(2028, 6, 30), 12);
    }

    private LotResponse response(Long id, Long medicamentId, String numeroLot, int quantite, LocalDate expiration) {
        return new LotResponse(id, numeroLot, expiration, quantite, medicamentId);
    }

    @Test
    void ajouterLot_retourne201LocationEtDatesIso() throws Exception {
        LotRequest request = validRequest();
        when(lotService.ajouterLot(eq(1L), any(LotRequest.class)))
            .thenReturn(response(7L, 1L, request.numeroLot(), 12, request.dateExpiration()));

        mockMvc.perform(post(BASE_URL).contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isCreated())
            .andExpect(header().string("Location", "http://localhost" + BASE_URL + "/7"))
            .andExpect(jsonPath("$.id").value(7))
            .andExpect(jsonPath("$.medicamentId").value(1))
            .andExpect(jsonPath("$.numeroLot").value("LOT-TEST-001"))
            .andExpect(jsonPath("$.dateExpiration").value("2028-06-30"))
            .andExpect(jsonPath("$.quantite").value(12));

        verify(lotService).ajouterLot(1L, request);
    }

    @Test
    void ajouterLot_numeroVide_retourne400SansAppelService() throws Exception {
        LotRequest invalid = new LotRequest("  ", LocalDate.of(2028, 6, 30), 1);
        mockMvc.perform(post(BASE_URL).contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invalid)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fieldErrors.numeroLot").exists());
        verifyNoInteractions(lotService);
    }

    @Test
    void ajouterLot_numeroTropLong_retourne400() throws Exception {
        LotRequest invalid = new LotRequest("x".repeat(256), LocalDate.of(2028, 6, 30), 1);
        mockMvc.perform(post(BASE_URL).contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invalid)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fieldErrors.numeroLot").exists());
        verifyNoInteractions(lotService);
    }

    @Test
    void ajouterLot_dateAbsente_retourne400() throws Exception {
        mockMvc.perform(post(BASE_URL).contentType(MediaType.APPLICATION_JSON)
                .content("{\"numeroLot\":\"LOT-1\",\"quantite\":1}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fieldErrors.dateExpiration").exists());
        verifyNoInteractions(lotService);
    }

    @Test
    void ajouterLot_dateMalFormatee_retourne400() throws Exception {
        mockMvc.perform(post(BASE_URL).contentType(MediaType.APPLICATION_JSON)
                .content("{\"numeroLot\":\"LOT-1\",\"dateExpiration\":\"30/06/2028\",\"quantite\":1}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400));
        verifyNoInteractions(lotService);
    }

    @Test
    void ajouterLot_quantiteAbsente_retourne400() throws Exception {
        mockMvc.perform(post(BASE_URL).contentType(MediaType.APPLICATION_JSON)
                .content("{\"numeroLot\":\"LOT-1\",\"dateExpiration\":\"2028-06-30\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fieldErrors.quantite").exists());
        verifyNoInteractions(lotService);
    }

    @Test
    void ajouterLot_quantiteNegative_retourne400() throws Exception {
        LotRequest invalid = new LotRequest("LOT-1", LocalDate.of(2028, 6, 30), -1);
        mockMvc.perform(post(BASE_URL).contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invalid)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fieldErrors.quantite").exists());
        verifyNoInteractions(lotService);
    }

    @Test
    void ajouterLot_zeroEtDatePasseeSontAcceptesParF15() throws Exception {
        LotRequest request = new LotRequest("LOT-EXPIRE", LocalDate.now().minusDays(1), 0);
        when(lotService.ajouterLot(eq(1L), any(LotRequest.class)))
            .thenReturn(response(8L, 1L, request.numeroLot(), 0, request.dateExpiration()));
        mockMvc.perform(post(BASE_URL).contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.dateExpiration").value(request.dateExpiration().toString()))
            .andExpect(jsonPath("$.quantite").value(0));
        verify(lotService).ajouterLot(1L, request);
    }

    @Test
    void ajouterLot_medicamentInexistant_retourne404() throws Exception {
        when(lotService.ajouterLot(eq(1L), any(LotRequest.class)))
            .thenThrow(new ResourceNotFoundException("Médicament introuvable avec l'id : 1"));
        mockMvc.perform(post(BASE_URL).contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validRequest())))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void ajouterLot_numeroDuplique_retourne409() throws Exception {
        when(lotService.ajouterLot(eq(1L), any(LotRequest.class)))
            .thenThrow(new DuplicateResourceException("Un lot avec ce numéro existe déjà pour ce médicament."));
        mockMvc.perform(post(BASE_URL).contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validRequest())))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.fieldErrors").isMap());
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1"})
    void ajouterLot_identifiantParentNonPositif_retourne400(String id) throws Exception {
        mockMvc.perform(post("/api/v1/medicaments/" + id + "/lots")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validRequest())))
            .andExpect(status().isBadRequest());
        verifyNoInteractions(lotService);
    }

    @Test
    void ajouterLot_identifiantParentNonNumerique_retourne400() throws Exception {
        mockMvc.perform(post("/api/v1/medicaments/abc/lots")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validRequest())))
            .andExpect(status().isBadRequest());
        verifyNoInteractions(lotService);
    }

    @Test
    void listerLots_retourneListeEtDatesIso() throws Exception {
        when(lotService.listerLots(1L)).thenReturn(List.of(response(7L, 1L, "LOT-1", 4, LocalDate.of(2028, 1, 2))));
        mockMvc.perform(get(BASE_URL))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].id").value(7))
            .andExpect(jsonPath("$[0].dateExpiration").value("2028-01-02"));
        verify(lotService).listerLots(1L);
    }

    @Test
    void listerLots_sansLot_retourneTableauVide() throws Exception {
        when(lotService.listerLots(1L)).thenReturn(List.of());
        mockMvc.perform(get(BASE_URL)).andExpect(status().isOk()).andExpect(content().json("[]"));
    }

    @Test
    void listerLots_medicamentInexistant_retourne404() throws Exception {
        when(lotService.listerLots(1L)).thenThrow(new ResourceNotFoundException("Médicament introuvable"));
        mockMvc.perform(get(BASE_URL)).andExpect(status().isNotFound());
    }

    @Test
    void obtenirLot_existant_retourne200() throws Exception {
        when(lotService.obtenirLot(1L, 7L)).thenReturn(response(7L, 1L, "LOT-1", 9, LocalDate.of(2028, 1, 2)));
        mockMvc.perform(get(BASE_URL + "/7"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(7))
            .andExpect(jsonPath("$.medicamentId").value(1));
    }

    @Test
    void obtenirLot_introuvable_retourne404() throws Exception {
        when(lotService.obtenirLot(1L, 7L)).thenThrow(new ResourceNotFoundException("Lot introuvable"));
        mockMvc.perform(get(BASE_URL + "/7")).andExpect(status().isNotFound());
    }

    @Test
    void obtenirLot_appartientAUnAutreMedicament_retourne404() throws Exception {
        when(lotService.obtenirLot(1L, 7L)).thenThrow(new ResourceNotFoundException("Lot introuvable pour ce médicament."));
        mockMvc.perform(get(BASE_URL + "/7")).andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "abc"})
    void obtenirLot_identifiantInvalide_retourne400(String id) throws Exception {
        mockMvc.perform(get("/api/v1/medicaments/1/lots/" + id)).andExpect(status().isBadRequest());
        verifyNoInteractions(lotService);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "abc"})
    void listerLots_identifiantParentInvalide_retourne400(String id) throws Exception {
        mockMvc.perform(get("/api/v1/medicaments/" + id + "/lots")).andExpect(status().isBadRequest());
        verifyNoInteractions(lotService);
    }

    @Test
    void modifierLot_reussit() throws Exception {
        LotRequest request = new LotRequest("LOT-UPDATED", LocalDate.of(2029, 5, 1), 5);
        when(lotService.modifierLot(eq(1L), eq(7L), any(LotRequest.class)))
            .thenReturn(response(7L, 1L, request.numeroLot(), request.quantite(), request.dateExpiration()));
        mockMvc.perform(put(BASE_URL + "/7").contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.numeroLot").value("LOT-UPDATED"))
            .andExpect(jsonPath("$.quantite").value(5));
        verify(lotService).modifierLot(1L, 7L, request);
    }

    @Test
    void modifierLot_corpsInvalideNeDeclenchePasService() throws Exception {
        LotRequest invalid = new LotRequest("", LocalDate.of(2028, 1, 1), -3);
        mockMvc.perform(put(BASE_URL + "/7").contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invalid)))
            .andExpect(status().isBadRequest());
        verifyNoInteractions(lotService);
    }

    @Test
    void modifierLot_medicamentInexistant_retourne404() throws Exception {
        when(lotService.modifierLot(eq(1L), eq(7L), any(LotRequest.class)))
            .thenThrow(new ResourceNotFoundException("Médicament introuvable"));
        mockMvc.perform(put(BASE_URL + "/7").contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validRequest())))
            .andExpect(status().isNotFound());
    }

    @Test
    void modifierLot_lotInexistant_retourne404() throws Exception {
        when(lotService.modifierLot(eq(1L), eq(7L), any(LotRequest.class)))
            .thenThrow(new ResourceNotFoundException("Lot introuvable"));
        mockMvc.perform(put(BASE_URL + "/7").contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validRequest())))
            .andExpect(status().isNotFound());
    }

    @Test
    void modifierLot_appartientAUnAutreMedicament_retourne404() throws Exception {
        when(lotService.modifierLot(eq(1L), eq(7L), any(LotRequest.class)))
            .thenThrow(new ResourceNotFoundException("Lot introuvable pour ce médicament."));
        mockMvc.perform(put(BASE_URL + "/7").contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validRequest())))
            .andExpect(status().isNotFound());
    }

    @Test
    void modifierLot_numeroDuplique_retourne409() throws Exception {
        when(lotService.modifierLot(eq(1L), eq(7L), any(LotRequest.class)))
            .thenThrow(new DuplicateResourceException("Un autre lot avec ce numéro existe déjà pour ce médicament."));
        mockMvc.perform(put(BASE_URL + "/7").contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validRequest())))
            .andExpect(status().isConflict());
    }

    @Test
    void supprimerLot_reussiRetourne204SansCorps() throws Exception {
        doNothing().when(lotService).supprimerLot(1L, 7L);
        mockMvc.perform(delete(BASE_URL + "/7"))
            .andExpect(status().isNoContent())
            .andExpect(content().string(""));
        verify(lotService).supprimerLot(1L, 7L);
    }

    @Test
    void supprimerLot_medicamentInexistant_retourne404() throws Exception {
        doThrow(new ResourceNotFoundException("Médicament introuvable")).when(lotService).supprimerLot(1L, 7L);
        mockMvc.perform(delete(BASE_URL + "/7")).andExpect(status().isNotFound());
    }

    @Test
    void supprimerLot_lotInexistant_retourne404() throws Exception {
        doThrow(new ResourceNotFoundException("Lot introuvable")).when(lotService).supprimerLot(1L, 7L);
        mockMvc.perform(delete(BASE_URL + "/7")).andExpect(status().isNotFound());
    }

    @Test
    void supprimerLot_appartientAUnAutreMedicament_retourne404() throws Exception {
        doThrow(new ResourceNotFoundException("Lot introuvable pour ce médicament."))
            .when(lotService).supprimerLot(1L, 7L);
        mockMvc.perform(delete(BASE_URL + "/7")).andExpect(status().isNotFound());
    }

    @Test
    void supprimerLot_contenantDuStock_retourne409() throws Exception {
        doThrow(new BusinessException("Impossible de supprimer un lot contenant encore du stock."))
            .when(lotService).supprimerLot(1L, 7L);
        mockMvc.perform(delete(BASE_URL + "/7"))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.status").value(409));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "abc"})
    void supprimerLot_identifiantInvalideNeDeclenchePasService(String id) throws Exception {
        mockMvc.perform(delete("/api/v1/medicaments/1/lots/" + id)).andExpect(status().isBadRequest());
        verifyNoInteractions(lotService);
    }

    @Test
    void erreursGenerales_sontCentraliseesEtNeRevelentPasLesDetailsInternes() throws Exception {
        mockMvc.perform(post(BASE_URL).contentType(MediaType.APPLICATION_JSON).content("{"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.timestamp").exists())
            .andExpect(jsonPath("$.error").value("Bad Request"))
            .andExpect(jsonPath("$.path").value(BASE_URL));
        mockMvc.perform(patch(BASE_URL)).andExpect(status().isMethodNotAllowed()).andExpect(header().exists("Allow"));
        mockMvc.perform(post(BASE_URL).contentType(MediaType.TEXT_PLAIN).content("texte"))
            .andExpect(status().isUnsupportedMediaType());

        when(lotService.listerLots(1L)).thenThrow(new RuntimeException("SQL internals password=secret"));
        mockMvc.perform(get(BASE_URL))
            .andExpect(status().isInternalServerError())
            .andExpect(jsonPath("$.status").value(500))
            .andExpect(content().string(not(containsString("password=secret"))))
            .andExpect(content().string(not(containsString("RuntimeException"))));
    }
}
