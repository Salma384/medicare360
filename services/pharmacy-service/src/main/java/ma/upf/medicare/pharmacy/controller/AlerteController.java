package ma.upf.medicare.pharmacy.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import ma.upf.medicare.pharmacy.dto.response.AlerteStockResponse;
import ma.upf.medicare.pharmacy.dto.response.PageResponse;
import ma.upf.medicare.pharmacy.mapper.AlerteStockMapper;
import ma.upf.medicare.pharmacy.service.AlerteService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/alertes")
@Tag(name = "Alertes de stock et péremption (F-17)", description = "Consultation et prise en compte des alertes")
public class AlerteController {

    private final AlerteService alerteService;
    private final AlerteStockMapper alerteStockMapper;

    public AlerteController(AlerteService alerteService, AlerteStockMapper alerteStockMapper) {
        this.alerteService = alerteService;
        this.alerteStockMapper = alerteStockMapper;
    }

    @GetMapping
    @Operation(summary = "Lister les alertes de stock (paginé)")
    public ResponseEntity<PageResponse<AlerteStockResponse>> lister(
            @PageableDefault(size = 20) Pageable pageable) {
        Page<AlerteStockResponse> page = alerteService.lister(pageable).map(alerteStockMapper::toResponse);
        return ResponseEntity.ok(PageResponse.from(page));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter une alerte par ID")
    public ResponseEntity<AlerteStockResponse> consulter(@PathVariable Long id) {
        return ResponseEntity.ok(alerteStockMapper.toResponse(alerteService.consulter(id)));
    }

    @PatchMapping("/{id}/prise-en-compte")
    @Operation(summary = "Prendre en compte une alerte")
    public ResponseEntity<AlerteStockResponse> prendreEnCompte(@PathVariable Long id) {
        return ResponseEntity.ok(alerteStockMapper.toResponse(alerteService.prendreEnCompte(id)));
    }
}
