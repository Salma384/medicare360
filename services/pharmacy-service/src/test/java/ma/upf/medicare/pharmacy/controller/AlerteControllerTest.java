package ma.upf.medicare.pharmacy.controller;

import ma.upf.medicare.pharmacy.dto.response.AlerteStockResponse;
import ma.upf.medicare.pharmacy.entity.AlerteStock;
import ma.upf.medicare.pharmacy.entity.Medicament;
import ma.upf.medicare.pharmacy.enums.StatutAlerte;
import ma.upf.medicare.pharmacy.enums.TypeAlerte;
import ma.upf.medicare.pharmacy.mapper.AlerteStockMapper;
import ma.upf.medicare.pharmacy.service.AlerteService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AlerteController.class)
class AlerteControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AlerteService alerteService;

    @MockitoBean
    private AlerteStockMapper alerteStockMapper;

    @Test
    void lister_retourne200() throws Exception {
        when(alerteService.lister(any(Pageable.class))).thenReturn(new PageImpl<>(List.of()));

        mockMvc.perform(get("/api/v1/alertes"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content").isArray());
    }

    @Test
    void prendreEnCompte_retourne200() throws Exception {
        Medicament m = new Medicament();
        m.setCode("MED-1");
        m.setNom("Paracétamol");
        AlerteStock a = new AlerteStock(TypeAlerte.STOCK_FAIBLE, m, null, 5L, 10, "Stock faible", null);
        AlerteStockResponse resp = new AlerteStockResponse(1L, TypeAlerte.STOCK_FAIBLE, StatutAlerte.PRISE_EN_COMPTE, 1L, "MED-1", "Paracétamol", null, null, 5L, 10, "Stock faible", null, Instant.now(), Instant.now(), null);
        when(alerteService.prendreEnCompte(1L)).thenReturn(a);
        when(alerteStockMapper.toResponse(a)).thenReturn(resp);

        mockMvc.perform(patch("/api/v1/alertes/1/prise-en-compte"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.statut").value("PRISE_EN_COMPTE"));
    }
}
