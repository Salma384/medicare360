package ma.upf.medicare.pharmacy.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import ma.upf.medicare.pharmacy.dto.response.MouvementStockResponse;
import ma.upf.medicare.pharmacy.dto.response.PageResponse;
import ma.upf.medicare.pharmacy.enums.TypeMouvement;
import ma.upf.medicare.pharmacy.mapper.MouvementStockMapper;
import ma.upf.medicare.pharmacy.service.StockMovementService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Mouvements de stock (F-18)", description = "Historique immuable des mouvements de stock")
public class MouvementStockController {

    private final StockMovementService stockMovementService;
    private final MouvementStockMapper mouvementStockMapper;

    public MouvementStockController(
            StockMovementService stockMovementService,
            MouvementStockMapper mouvementStockMapper) {
        this.stockMovementService = stockMovementService;
        this.mouvementStockMapper = mouvementStockMapper;
    }

    @GetMapping("/mouvements-stock")
    @Operation(summary = "Rechercher les mouvements de stock avec filtres et pagination")
    public ResponseEntity<PageResponse<MouvementStockResponse>> rechercher(
            @RequestParam(required = false) Long medicamentId,
            @RequestParam(required = false) Long lotId,
            @RequestParam(required = false) TypeMouvement type,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant debut,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant fin,
            @RequestParam(required = false) String referenceOperation,
            @PageableDefault(size = 20) Pageable pageable) {
        Page<MouvementStockResponse> page = stockMovementService
            .rechercherMouvements(medicamentId, lotId, type, debut, fin, referenceOperation, pageable)
            .map(mouvementStockMapper::toResponse);
        return ResponseEntity.ok(PageResponse.from(page));
    }

    @GetMapping("/mouvements-stock/{id}")
    @Operation(summary = "Consulter un mouvement de stock par ID")
    public ResponseEntity<MouvementStockResponse> consulter(@PathVariable Long id) {
        return ResponseEntity.ok(mouvementStockMapper.toResponse(stockMovementService.consulterMouvement(id)));
    }

    @GetMapping("/medicaments/{medicamentId}/mouvements-stock")
    @Operation(summary = "Lister les mouvements de stock d'un médicament")
    public ResponseEntity<PageResponse<MouvementStockResponse>> listerParMedicament(
            @PathVariable Long medicamentId,
            @PageableDefault(size = 20) Pageable pageable) {
        Page<MouvementStockResponse> page = stockMovementService
            .rechercherMouvements(medicamentId, null, null, null, null, null, pageable)
            .map(mouvementStockMapper::toResponse);
        return ResponseEntity.ok(PageResponse.from(page));
    }

    @GetMapping("/medicaments/{medicamentId}/lots/{lotId}/mouvements-stock")
    @Operation(summary = "Lister les mouvements de stock d'un lot")
    public ResponseEntity<PageResponse<MouvementStockResponse>> listerParLot(
            @PathVariable Long medicamentId,
            @PathVariable Long lotId,
            @PageableDefault(size = 20) Pageable pageable) {
        Page<MouvementStockResponse> page = stockMovementService
            .rechercherMouvements(medicamentId, lotId, null, null, null, null, pageable)
            .map(mouvementStockMapper::toResponse);
        return ResponseEntity.ok(PageResponse.from(page));
    }
}
