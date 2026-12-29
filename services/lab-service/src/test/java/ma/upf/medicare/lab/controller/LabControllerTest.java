package ma.upf.medicare.lab.controller;

import ma.upf.medicare.lab.entity.DemandeAnalyse;
import ma.upf.medicare.lab.repository.DemandeAnalyseRepository;
import ma.upf.medicare.lab.service.AnalyseService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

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

    @MockitoBean
    private DemandeAnalyseRepository demandeRepository;

    @Test
    void lister_retourne200() throws Exception {
        when(analyseService.lister(any(Pageable.class))).thenReturn(new PageImpl<>(List.of()));
        mockMvc.perform(get("/api/v1/analyses"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content").isArray());
    }

    @Test
    void consulter_retourne200() throws Exception {
        DemandeAnalyse d = new DemandeAnalyse("ANA-10", "PAT-1", "MED-1", "CONS-1");
        when(analyseService.consulter(1L)).thenReturn(d);
        mockMvc.perform(get("/api/v1/analyses/1"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.referenceDemande").value("ANA-10"));
    }
}
