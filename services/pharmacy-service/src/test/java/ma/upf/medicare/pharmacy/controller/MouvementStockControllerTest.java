package ma.upf.medicare.pharmacy.controller;

import ma.upf.medicare.pharmacy.mapper.MouvementStockMapper;
import ma.upf.medicare.pharmacy.service.StockMovementService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(MouvementStockController.class)
class MouvementStockControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private StockMovementService stockMovementService;

    @MockitoBean
    private MouvementStockMapper mouvementStockMapper;

    @Test
    void rechercher_retourne200() throws Exception {
        when(stockMovementService.rechercherMouvements(isNull(), isNull(), isNull(), isNull(), isNull(), isNull(), any(Pageable.class)))
            .thenReturn(new PageImpl<>(List.of()));

        mockMvc.perform(get("/api/v1/mouvements-stock"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content").isArray());
    }
}
