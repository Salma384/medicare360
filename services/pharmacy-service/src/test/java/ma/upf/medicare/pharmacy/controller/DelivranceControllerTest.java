package ma.upf.medicare.pharmacy.controller;

import ma.upf.medicare.pharmacy.dto.response.DelivranceResponse;
import ma.upf.medicare.pharmacy.entity.Delivrance;
import ma.upf.medicare.pharmacy.exception.BusinessException;
import ma.upf.medicare.pharmacy.exception.ResourceNotFoundException;
import ma.upf.medicare.pharmacy.mapper.DelivranceMapper;
import ma.upf.medicare.pharmacy.repository.DelivranceRepository;
import ma.upf.medicare.pharmacy.service.DelivranceService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(DelivranceController.class)
class DelivranceControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DelivranceService delivranceService;

    @MockitoBean
    private DelivranceRepository delivranceRepository;

    @MockitoBean
    private DelivranceMapper delivranceMapper;

    @Test
    void delivrer_nouvelle_retourne201() throws Exception {
        Delivrance d = new Delivrance("ORD-2026-001", "key-1", "PAT-1", null);
        DelivranceResponse resp = new DelivranceResponse(1L, "ORD-2026-001", "key-1", null, null, Instant.now(), BigDecimal.TEN, List.of());
        when(delivranceRepository.findByCleIdempotence("key-1")).thenReturn(Optional.empty());
        when(delivranceService.delivrerOrdonnance("ORD-2026-001", "key-1")).thenReturn(d);
        when(delivranceMapper.toResponse(d)).thenReturn(resp);

        mockMvc.perform(post("/api/v1/delivrances")
                .header("Idempotency-Key", "key-1")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"referenceOrdonnance\":\"ORD-2026-001\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.referenceOrdonnance").value("ORD-2026-001"));
    }

    @Test
    void delivrer_rejeuIdempotent_retourne200() throws Exception {
        Delivrance d = new Delivrance("ORD-2026-001", "key-1", "PAT-1", null);
        DelivranceResponse resp = new DelivranceResponse(1L, "ORD-2026-001", "key-1", null, null, Instant.now(), BigDecimal.TEN, List.of());
        when(delivranceRepository.findByCleIdempotence("key-1")).thenReturn(Optional.of(d));
        when(delivranceService.delivrerOrdonnance("ORD-2026-001", "key-1")).thenReturn(d);
        when(delivranceMapper.toResponse(d)).thenReturn(resp);

        mockMvc.perform(post("/api/v1/delivrances")
                .header("Idempotency-Key", "key-1")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"referenceOrdonnance\":\"ORD-2026-001\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.cleIdempotence").value("key-1"));
    }

    @Test
    void delivrer_stockInsuffisant_retourne400() throws Exception {
        when(delivranceRepository.findByCleIdempotence("key-2")).thenReturn(Optional.empty());
        when(delivranceService.delivrerOrdonnance("ORD-2026-002", "key-2"))
            .thenThrow(new BusinessException("Stock délivrable insuffisant"));

        mockMvc.perform(post("/api/v1/delivrances")
                .header("Idempotency-Key", "key-2")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"referenceOrdonnance\":\"ORD-2026-002\"}"))
            .andExpect(status().isConflict());
    }

    @Test
    void lister_retournePage200() throws Exception {
        when(delivranceService.lister(any(Pageable.class))).thenReturn(new PageImpl<>(List.of()));

        mockMvc.perform(get("/api/v1/delivrances"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content").isArray());
    }

    @Test
    void consulter_introuvable_retourne404() throws Exception {
        when(delivranceService.consulter(999L)).thenThrow(new ResourceNotFoundException("Délivrance introuvable"));

        mockMvc.perform(get("/api/v1/delivrances/999"))
            .andExpect(status().isNotFound());
    }
}
