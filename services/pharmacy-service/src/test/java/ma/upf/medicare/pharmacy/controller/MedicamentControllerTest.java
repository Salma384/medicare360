package ma.upf.medicare.pharmacy.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import ma.upf.medicare.pharmacy.dto.request.MedicamentRequest;
import ma.upf.medicare.pharmacy.dto.response.MedicamentResponse;
import ma.upf.medicare.pharmacy.exception.BusinessException;
import ma.upf.medicare.pharmacy.exception.DuplicateResourceException;
import ma.upf.medicare.pharmacy.exception.ResourceNotFoundException;
import ma.upf.medicare.pharmacy.service.MedicamentService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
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

@WebMvcTest(MedicamentController.class)
class MedicamentControllerTest {

    private static final String BASE_URL = "/api/v1/medicaments";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private MedicamentService medicamentService;

    @MockitoBean
    private ma.upf.medicare.pharmacy.service.DelivranceService delivranceService;

    private MedicamentRequest buildValidRequest() {
        return new MedicamentRequest(
            "MED-TEST-001",
            "Paracétamol",
            "500mg",
            "Comprimé",
            new BigDecimal("15.00"),
            10
        );
    }

    private MedicamentResponse buildResponse(Long id) {
        return new MedicamentResponse(
            id,
            "MED-TEST-001",
            "Paracétamol",
            "500mg",
            "Comprimé",
            new BigDecimal("15.00"),
            10,
            0L
        );
    }

    // ==================== A. Création — POST ====================

    @Test
    @DisplayName("POST /api/v1/medicaments - Création réussie retourne 201 avec header Location et corps JSON")
    void creerMedicament_valide_retourne201() throws Exception {
        MedicamentRequest request = buildValidRequest();
        MedicamentResponse response = buildResponse(1L);
        when(medicamentService.creerMedicament(any(MedicamentRequest.class))).thenReturn(response);

        mockMvc.perform(post(BASE_URL)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isCreated())
            .andExpect(header().string("Location", "http://localhost/api/v1/medicaments/1"))
            .andExpect(jsonPath("$.id").value(1))
            .andExpect(jsonPath("$.code").value("MED-TEST-001"))
            .andExpect(jsonPath("$.nom").value("Paracétamol"))
            .andExpect(jsonPath("$.dosage").value("500mg"))
            .andExpect(jsonPath("$.forme").value("Comprimé"))
            .andExpect(jsonPath("$.prixUnitaire").value(15.00))
            .andExpect(jsonPath("$.seuilAlerte").value(10))
            .andExpect(jsonPath("$.stockTotal").value(0));

        verify(medicamentService).creerMedicament(eq(request));
    }

    @Test
    @DisplayName("POST /api/v1/medicaments - Code vide retourne 400")
    void creerMedicament_codeVide_retourne400() throws Exception {
        MedicamentRequest request = new MedicamentRequest(
            "   ", "Paracétamol", "500mg", "Comprimé", new BigDecimal("15.00"), 10
        );

        mockMvc.perform(post(BASE_URL)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400))
            .andExpect(jsonPath("$.fieldErrors.code").exists());

        verifyNoInteractions(medicamentService);
    }

    @Test
    @DisplayName("POST /api/v1/medicaments - Nom vide retourne 400")
    void creerMedicament_nomVide_retourne400() throws Exception {
        MedicamentRequest request = new MedicamentRequest(
            "MED-TEST-001", "", "500mg", "Comprimé", new BigDecimal("15.00"), 10
        );

        mockMvc.perform(post(BASE_URL)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400))
            .andExpect(jsonPath("$.fieldErrors.nom").exists());

        verifyNoInteractions(medicamentService);
    }

    @Test
    @DisplayName("POST /api/v1/medicaments - Prix négatif retourne 400")
    void creerMedicament_prixNegatif_retourne400() throws Exception {
        MedicamentRequest request = new MedicamentRequest(
            "MED-TEST-001", "Paracétamol", "500mg", "Comprimé", new BigDecimal("-1.00"), 10
        );

        mockMvc.perform(post(BASE_URL)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400))
            .andExpect(jsonPath("$.fieldErrors.prixUnitaire").exists());

        verifyNoInteractions(medicamentService);
    }

    @Test
    @DisplayName("POST /api/v1/medicaments - Seuil d'alerte négatif retourne 400")
    void creerMedicament_seuilNegatif_retourne400() throws Exception {
        MedicamentRequest request = new MedicamentRequest(
            "MED-TEST-001", "Paracétamol", "500mg", "Comprimé", new BigDecimal("15.00"), -5
        );

        mockMvc.perform(post(BASE_URL)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400))
            .andExpect(jsonPath("$.fieldErrors.seuilAlerte").exists());

        verifyNoInteractions(medicamentService);
    }

    @Test
    @DisplayName("POST /api/v1/medicaments - Code dupliqué retourne 409")
    void creerMedicament_codeDuplique_retourne409() throws Exception {
        MedicamentRequest request = buildValidRequest();
        when(medicamentService.creerMedicament(any(MedicamentRequest.class)))
            .thenThrow(new DuplicateResourceException("Un médicament avec ce code existe déjà."));

        mockMvc.perform(post(BASE_URL)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.status").value(409))
            .andExpect(jsonPath("$.message").value("Un médicament avec ce code existe déjà."));
    }

    @Test
    @DisplayName("POST /api/v1/medicaments - JSON mal formé retourne 400")
    void creerMedicament_jsonMalForme_retourne400() throws Exception {
        mockMvc.perform(post(BASE_URL)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{ \"code\": \"MED-001\", "))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(medicamentService);
    }

    @Test
    @DisplayName("POST /api/v1/medicaments - Type de contenu non supporté retourne 415")
    void creerMedicament_contentTypeNonSupporte_retourne415() throws Exception {
        mockMvc.perform(post(BASE_URL)
                .contentType(MediaType.TEXT_PLAIN)
                .content("texte brut"))
            .andExpect(status().isUnsupportedMediaType());

        verifyNoInteractions(medicamentService);
    }

    // ==================== B. Liste et pagination — GET ====================

    @Test
    @DisplayName("GET /api/v1/medicaments - Paramètres par défaut retourne 200 et Pageable (0, 20, id ASC)")
    void listerMedicaments_parametresParDefaut_retourne200() throws Exception {
        Page<MedicamentResponse> page = new PageImpl<>(
            List.of(buildResponse(1L)),
            PageRequest.of(0, 20, Sort.by(Sort.Direction.ASC, "id")),
            1
        );
        when(medicamentService.listerMedicaments(isNull(), any(Pageable.class))).thenReturn(page);

        mockMvc.perform(get(BASE_URL))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content", hasSize(1)))
            .andExpect(jsonPath("$.content[0].id").value(1))
            .andExpect(jsonPath("$.page").value(0))
            .andExpect(jsonPath("$.size").value(20))
            .andExpect(jsonPath("$.totalElements").value(1))
            .andExpect(jsonPath("$.totalPages").value(1));

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(medicamentService).listerMedicaments(isNull(), pageableCaptor.capture());
        Pageable captured = pageableCaptor.getValue();
        assertThat(captured.getPageNumber()).isEqualTo(0);
        assertThat(captured.getPageSize()).isEqualTo(20);
        assertThat(captured.getSort().getOrderFor("id")).isNotNull();
        assertThat(captured.getSort().getOrderFor("id").getDirection()).isEqualTo(Sort.Direction.ASC);
    }

    @Test
    @DisplayName("GET /api/v1/medicaments?recherche=para - Transmet le filtre recherche au service")
    void listerMedicaments_avecRecherche_retourne200() throws Exception {
        Page<MedicamentResponse> page = new PageImpl<>(
            List.of(buildResponse(1L)),
            PageRequest.of(0, 20, Sort.by(Sort.Direction.ASC, "id")),
            1
        );
        when(medicamentService.listerMedicaments(eq("para"), any(Pageable.class))).thenReturn(page);

        mockMvc.perform(get(BASE_URL).param("recherche", "para"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content", hasSize(1)));

        verify(medicamentService).listerMedicaments(eq("para"), any(Pageable.class));
    }

    @Test
    @DisplayName("GET /api/v1/medicaments - Liste vide retourne la structure PageResponse attendue")
    void listerMedicaments_listeVide_retourne200() throws Exception {
        Page<MedicamentResponse> emptyPage = new PageImpl<>(
            List.of(),
            PageRequest.of(0, 20, Sort.by(Sort.Direction.ASC, "id")),
            0
        );
        when(medicamentService.listerMedicaments(isNull(), any(Pageable.class))).thenReturn(emptyPage);

        mockMvc.perform(get(BASE_URL))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content", hasSize(0)))
            .andExpect(jsonPath("$.page").value(0))
            .andExpect(jsonPath("$.size").value(20))
            .andExpect(jsonPath("$.totalElements").value(0))
            .andExpect(jsonPath("$.totalPages").value(0));
    }

    @Test
    @DisplayName("GET /api/v1/medicaments - Pagination personnalisée et tri descendant")
    void listerMedicaments_paginationPersonnaliseeEtTriDesc_retourne200() throws Exception {
        Page<MedicamentResponse> page = new PageImpl<>(
            List.of(),
            PageRequest.of(2, 50, Sort.by(Sort.Direction.DESC, "nom")),
            100
        );
        when(medicamentService.listerMedicaments(isNull(), any(Pageable.class))).thenReturn(page);

        mockMvc.perform(get(BASE_URL)
                .param("page", "2")
                .param("size", "50")
                .param("sortBy", "nom")
                .param("direction", "desc"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.page").value(2))
            .andExpect(jsonPath("$.size").value(50));

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(medicamentService).listerMedicaments(isNull(), pageableCaptor.capture());
        Pageable captured = pageableCaptor.getValue();
        assertThat(captured.getPageNumber()).isEqualTo(2);
        assertThat(captured.getPageSize()).isEqualTo(50);
        assertThat(captured.getSort().getOrderFor("nom")).isNotNull();
        assertThat(captured.getSort().getOrderFor("nom").getDirection()).isEqualTo(Sort.Direction.DESC);
        assertThat(captured.getSort().getOrderFor("id")).isNotNull();
        assertThat(captured.getSort().getOrderFor("id").getDirection()).isEqualTo(Sort.Direction.DESC);
    }

    @ParameterizedTest
    @ValueSource(strings = {"id", "code", "nom", "dosage", "forme", "prixUnitaire", "seuilAlerte"})
    @DisplayName("GET /api/v1/medicaments - Toutes les propriétés de tri autorisées sont acceptées en ASC")
    void listerMedicaments_proprietesTriAutorisees_retourne200(String sortBy) throws Exception {
        Page<MedicamentResponse> page = new PageImpl<>(List.of(), PageRequest.of(0, 20), 0);
        when(medicamentService.listerMedicaments(isNull(), any(Pageable.class))).thenReturn(page);

        mockMvc.perform(get(BASE_URL)
                .param("sortBy", sortBy)
                .param("direction", "asc"))
            .andExpect(status().isOk());

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(medicamentService).listerMedicaments(isNull(), pageableCaptor.capture());
        assertThat(pageableCaptor.getValue().getSort().getOrderFor(sortBy)).isNotNull();
    }

    @Test
    @DisplayName("GET /api/v1/medicaments - Page négative retourne 400")
    void listerMedicaments_pageNegative_retourne400() throws Exception {
        mockMvc.perform(get(BASE_URL).param("page", "-1"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(medicamentService);
    }

    @Test
    @DisplayName("GET /api/v1/medicaments - Taille égale à zéro retourne 400")
    void listerMedicaments_tailleZero_retourne400() throws Exception {
        mockMvc.perform(get(BASE_URL).param("size", "0"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(medicamentService);
    }

    @Test
    @DisplayName("GET /api/v1/medicaments - Taille supérieure à 100 retourne 400")
    void listerMedicaments_tailleSuperieure100_retourne400() throws Exception {
        mockMvc.perform(get(BASE_URL).param("size", "101"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(medicamentService);
    }

    @Test
    @DisplayName("GET /api/v1/medicaments - Propriété de tri interdite retourne 400")
    void listerMedicaments_sortByInterdit_retourne400() throws Exception {
        mockMvc.perform(get(BASE_URL).param("sortBy", "motDePasse"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400))
            .andExpect(jsonPath("$.path").value(BASE_URL));

        verifyNoInteractions(medicamentService);
    }

    @Test
    @DisplayName("GET /api/v1/medicaments - Direction de tri invalide retourne 400")
    void listerMedicaments_directionInvalide_retourne400() throws Exception {
        mockMvc.perform(get(BASE_URL).param("direction", "invalid"))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(medicamentService);
    }

    @Test
    @DisplayName("GET /api/v1/medicaments - Paramètre numérique mal formé retourne 400")
    void listerMedicaments_parametreNumeriqueMalForme_retourne400() throws Exception {
        mockMvc.perform(get(BASE_URL).param("page", "abc"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(medicamentService);
    }

    // ==================== C. Consultation par ID — GET ====================

    @Test
    @DisplayName("GET /api/v1/medicaments/{id} - Médicament existant retourne 200")
    void obtenirMedicament_existant_retourne200() throws Exception {
        when(medicamentService.obtenirMedicament(1L)).thenReturn(buildResponse(1L));

        mockMvc.perform(get(BASE_URL + "/1"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(1))
            .andExpect(jsonPath("$.code").value("MED-TEST-001"));

        verify(medicamentService).obtenirMedicament(1L);
    }

    @Test
    @DisplayName("GET /api/v1/medicaments/{id} - Médicament inexistant retourne 404")
    void obtenirMedicament_inexistant_retourne404() throws Exception {
        when(medicamentService.obtenirMedicament(99L))
            .thenThrow(new ResourceNotFoundException("Médicament introuvable avec l'id : 99"));

        mockMvc.perform(get(BASE_URL + "/99"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.status").value(404));
    }

    @ParameterizedTest
    @ValueSource(strings = {"-1", "0"})
    @DisplayName("GET /api/v1/medicaments/{id} - Identifiant négatif ou zéro retourne 400")
    void obtenirMedicament_idInvalide_retourne400(String id) throws Exception {
        mockMvc.perform(get(BASE_URL + "/" + id))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(medicamentService);
    }

    @Test
    @DisplayName("GET /api/v1/medicaments/{id} - Identifiant non numérique retourne 400")
    void obtenirMedicament_idNonNumerique_retourne400() throws Exception {
        mockMvc.perform(get(BASE_URL + "/abc"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(medicamentService);
    }

    // ==================== D. Consultation par code — GET ====================

    @Test
    @DisplayName("GET /api/v1/medicaments/code/{code} - Code existant retourne 200")
    void obtenirMedicamentParCode_existant_retourne200() throws Exception {
        when(medicamentService.obtenirMedicamentParCode("MED-TEST-001")).thenReturn(buildResponse(1L));

        mockMvc.perform(get(BASE_URL + "/code/MED-TEST-001"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value("MED-TEST-001"));

        verify(medicamentService).obtenirMedicamentParCode("MED-TEST-001");
    }

    @Test
    @DisplayName("GET /api/v1/medicaments/code/{code} - Code inexistant retourne 404")
    void obtenirMedicamentParCode_inexistant_retourne404() throws Exception {
        when(medicamentService.obtenirMedicamentParCode("INCONNU"))
            .thenThrow(new ResourceNotFoundException("Médicament introuvable avec le code : INCONNU"));

        mockMvc.perform(get(BASE_URL + "/code/INCONNU"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    @DisplayName("GET /api/v1/medicaments/code/{code} - Code composé uniquement d'espaces retourne 400")
    void obtenirMedicamentParCode_espacesUniquement_retourne400() throws Exception {
        mockMvc.perform(get(BASE_URL + "/code/   "))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(medicamentService);
    }

    // ==================== E. Modification — PUT ====================

    @Test
    @DisplayName("PUT /api/v1/medicaments/{id} - Modification réussie retourne 200")
    void modifierMedicament_valide_retourne200() throws Exception {
        MedicamentRequest request = buildValidRequest();
        MedicamentResponse response = buildResponse(1L);
        when(medicamentService.modifierMedicament(eq(1L), any(MedicamentRequest.class))).thenReturn(response);

        mockMvc.perform(put(BASE_URL + "/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(1))
            .andExpect(jsonPath("$.code").value("MED-TEST-001"));

        verify(medicamentService).modifierMedicament(eq(1L), eq(request));
    }

    @Test
    @DisplayName("PUT /api/v1/medicaments/{id} - Corps invalide retourne 400")
    void modifierMedicament_corpsInvalide_retourne400() throws Exception {
        MedicamentRequest invalid = new MedicamentRequest(
            "", "Paracétamol", "500mg", "Comprimé", new BigDecimal("15.00"), 10
        );

        mockMvc.perform(put(BASE_URL + "/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invalid)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(medicamentService);
    }

    @Test
    @DisplayName("PUT /api/v1/medicaments/{id} - Identifiant invalide retourne 400")
    void modifierMedicament_idInvalide_retourne400() throws Exception {
        mockMvc.perform(put(BASE_URL + "/0")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(buildValidRequest())))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(medicamentService);
    }

    @Test
    @DisplayName("PUT /api/v1/medicaments/{id} - Médicament inexistant retourne 404")
    void modifierMedicament_inexistant_retourne404() throws Exception {
        when(medicamentService.modifierMedicament(eq(99L), any(MedicamentRequest.class)))
            .thenThrow(new ResourceNotFoundException("Médicament introuvable avec l'id : 99"));

        mockMvc.perform(put(BASE_URL + "/99")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(buildValidRequest())))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    @DisplayName("PUT /api/v1/medicaments/{id} - Code déjà utilisé retourne 409")
    void modifierMedicament_codeDuplique_retourne409() throws Exception {
        when(medicamentService.modifierMedicament(eq(1L), any(MedicamentRequest.class)))
            .thenThrow(new DuplicateResourceException("Un autre médicament utilise déjà ce code."));

        mockMvc.perform(put(BASE_URL + "/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(buildValidRequest())))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.status").value(409));
    }

    // ==================== F. Suppression — DELETE ====================

    @Test
    @DisplayName("DELETE /api/v1/medicaments/{id} - Suppression réussie retourne 204 sans corps")
    void supprimerMedicament_valide_retourne204() throws Exception {
        doNothing().when(medicamentService).supprimerMedicament(1L);

        mockMvc.perform(delete(BASE_URL + "/1"))
            .andExpect(status().isNoContent())
            .andExpect(content().string(""));

        verify(medicamentService).supprimerMedicament(1L);
    }

    @Test
    @DisplayName("DELETE /api/v1/medicaments/{id} - Médicament inexistant retourne 404")
    void supprimerMedicament_inexistant_retourne404() throws Exception {
        doThrow(new ResourceNotFoundException("Médicament introuvable avec l'id : 99"))
            .when(medicamentService).supprimerMedicament(99L);

        mockMvc.perform(delete(BASE_URL + "/99"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    @DisplayName("DELETE /api/v1/medicaments/{id} - Médicament possédant des lots retourne 409")
    void supprimerMedicament_avecLots_retourne409() throws Exception {
        doThrow(new BusinessException("Impossible de supprimer un médicament possédant des lots."))
            .when(medicamentService).supprimerMedicament(1L);

        mockMvc.perform(delete(BASE_URL + "/1"))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    @DisplayName("DELETE /api/v1/medicaments/{id} - Identifiant invalide retourne 400")
    void supprimerMedicament_idInvalide_retourne400() throws Exception {
        mockMvc.perform(delete(BASE_URL + "/-5"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(medicamentService);
    }

    // ==================== G. Gestion générale des erreurs ====================

    @Test
    @DisplayName("PATCH /api/v1/medicaments/1 - Méthode HTTP non autorisée retourne 405")
    void methodeNonAutorisee_retourne405() throws Exception {
        mockMvc.perform(patch(BASE_URL + "/1"))
            .andExpect(status().isMethodNotAllowed());

        verifyNoInteractions(medicamentService);
    }

    @Test
    @DisplayName("GET /api/v1/medicaments/1 - Erreur interne inattendue retourne 500 sans stack trace")
    void erreurInterneInattendue_retourne500SansStackTrace() throws Exception {
        when(medicamentService.obtenirMedicament(1L))
            .thenThrow(new RuntimeException("Erreur SQL sensible : password=secret"));

        mockMvc.perform(get(BASE_URL + "/1"))
            .andExpect(status().isInternalServerError())
            .andExpect(jsonPath("$.status").value(500))
            .andExpect(jsonPath("$.message").value("Une erreur interne inattendue est survenue."))
            .andExpect(content().string(not(containsString("RuntimeException"))))
            .andExpect(content().string(not(containsString("password=secret"))));
    }
}
