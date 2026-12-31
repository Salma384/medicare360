package ma.upf.medicare.lab.controller;

import ma.upf.medicare.lab.dto.DemandeAnalyseResponse;
import ma.upf.medicare.lab.enums.StatutAnalyse;
import ma.upf.medicare.lab.service.AnalyseService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(LabController.class)
class LabControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AnalyseService analyseService;

    @Test
    void lister_retourne200() throws Exception {
        when(analyseService.listerDtos(any(Pageable.class))).thenReturn(new PageImpl<>(List.of()));
        mockMvc.perform(get("/api/v1/analyses"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content").isArray());
    }

    @Test
    void consulter_retourne200() throws Exception {
        DemandeAnalyseResponse dto = new DemandeAnalyseResponse(
            1L, "ANA-10", "PAT-1", "MED-1", "CONS-1", StatutAnalyse.DEMANDEE, Instant.now(), List.of());
        when(analyseService.consulterDto(1L)).thenReturn(dto);
        mockMvc.perform(get("/api/v1/analyses/1"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.referenceDemande").value("ANA-10"));
    }
}
