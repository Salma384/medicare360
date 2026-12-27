package ma.upf.medicare.pharmacy.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import ma.upf.medicare.pharmacy.dto.request.AjustementStockRequest;
import ma.upf.medicare.pharmacy.dto.request.EntreeStockRequest;
import ma.upf.medicare.pharmacy.dto.request.LotRequest;
import ma.upf.medicare.pharmacy.dto.response.LotResponse;
import ma.upf.medicare.pharmacy.dto.response.MouvementStockResponse;
import ma.upf.medicare.pharmacy.entity.MouvementStock;
import ma.upf.medicare.pharmacy.mapper.MouvementStockMapper;
import ma.upf.medicare.pharmacy.service.LotService;
import ma.upf.medicare.pharmacy.service.StockMovementService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/medicaments/{medicamentId}/lots")
@Validated
@Tag(name = "Lots", description = "Gestion des lots du catalogue F-15")
public class LotController {

    private final LotService lotService;
    private final StockMovementService stockMovementService;
    private final MouvementStockMapper mouvementStockMapper;

    public LotController(
            LotService lotService,
            StockMovementService stockMovementService,
            MouvementStockMapper mouvementStockMapper) {
        this.lotService = lotService;
        this.stockMovementService = stockMovementService;
        this.mouvementStockMapper = mouvementStockMapper;
    }

    @PostMapping
    @Operation(summary = "Ajouter un lot à un médicament")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Lot créé"),
        @ApiResponse(responseCode = "400", description = "Identifiant ou corps invalide"),
        @ApiResponse(responseCode = "404", description = "Médicament introuvable"),
        @ApiResponse(responseCode = "415", description = "Type de contenu non supporté"),
        @ApiResponse(responseCode = "409", description = "Numéro de lot déjà utilisé pour ce médicament")
    })
    public ResponseEntity<LotResponse> ajouterLot(
            @Parameter(description = "Identifiant positif du médicament", example = "1")
            @PathVariable @Positive Long medicamentId,
            @Valid @RequestBody LotRequest request) {
        LotResponse created = lotService.ajouterLot(medicamentId, request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
            .path("/{lotId}")
            .buildAndExpand(created.id())
            .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping
    @Operation(summary = "Lister les lots d’un médicament")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Liste des lots, éventuellement vide"),
        @ApiResponse(responseCode = "400", description = "Identifiant invalide"),
        @ApiResponse(responseCode = "404", description = "Médicament introuvable")
    })
    public ResponseEntity<List<LotResponse>> listerLots(
            @Parameter(description = "Identifiant positif du médicament", example = "1")
            @PathVariable @Positive Long medicamentId) {
        return ResponseEntity.ok(lotService.listerLots(medicamentId));
    }

    @GetMapping("/{lotId}")
    @Operation(summary = "Consulter un lot d’un médicament")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Lot trouvé"),
        @ApiResponse(responseCode = "400", description = "Identifiant invalide"),
        @ApiResponse(responseCode = "404", description = "Médicament ou lot introuvable")
    })
    public ResponseEntity<LotResponse> obtenirLot(
            @PathVariable @Positive Long medicamentId,
            @PathVariable @Positive Long lotId) {
        return ResponseEntity.ok(lotService.obtenirLot(medicamentId, lotId));
    }

    @PutMapping("/{lotId}")
    @Operation(summary = "Modifier un lot d’un médicament")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Lot modifié"),
        @ApiResponse(responseCode = "400", description = "Identifiant ou corps invalide"),
        @ApiResponse(responseCode = "404", description = "Médicament ou lot introuvable"),
        @ApiResponse(responseCode = "415", description = "Type de contenu non supporté"),
        @ApiResponse(responseCode = "409", description = "Numéro de lot déjà utilisé pour ce médicament")
    })
    public ResponseEntity<LotResponse> modifierLot(
            @PathVariable @Positive Long medicamentId,
            @PathVariable @Positive Long lotId,
            @Valid @RequestBody LotRequest request) {
        return ResponseEntity.ok(lotService.modifierLot(medicamentId, lotId, request));
    }

    @PostMapping("/{lotId}/entrees")
    @Operation(summary = "Enregistrer une entrée de stock sur un lot (F-18)")
    public ResponseEntity<MouvementStockResponse> enregistrerEntree(
            @PathVariable @Positive Long medicamentId,
            @PathVariable @Positive Long lotId,
            @Valid @RequestBody EntreeStockRequest request) {
        MouvementStock mouvement = stockMovementService.enregistrerEntree(
            medicamentId, lotId, request.quantite(), request.motif(), "API-ENTREE-" + lotId + "-" + System.nanoTime());
        return ResponseEntity.status(HttpStatus.CREATED).body(mouvementStockMapper.toResponse(mouvement));
    }

    @PostMapping("/{lotId}/ajustements")
    @Operation(summary = "Enregistrer un ajustement d'inventaire sur un lot (F-18)")
    public ResponseEntity<MouvementStockResponse> enregistrerAjustement(
            @PathVariable @Positive Long medicamentId,
            @PathVariable @Positive Long lotId,
            @Valid @RequestBody AjustementStockRequest request) {
        MouvementStock mouvement = stockMovementService.enregistrerAjustement(
            medicamentId, lotId, request.nouvelleQuantite(), request.motif(), "API-AJUST-" + lotId + "-" + System.nanoTime());
        if (mouvement == null) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(mouvementStockMapper.toResponse(mouvement));
    }

    @DeleteMapping("/{lotId}")
    @Operation(summary = "Supprimer un lot épuisé")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Lot supprimé sans corps"),
        @ApiResponse(responseCode = "400", description = "Identifiant invalide"),
        @ApiResponse(responseCode = "404", description = "Médicament ou lot introuvable"),
        @ApiResponse(responseCode = "409", description = "Le lot contient encore du stock")
    })
    public ResponseEntity<Void> supprimerLot(
            @PathVariable @Positive Long medicamentId,
            @PathVariable @Positive Long lotId) {
        lotService.supprimerLot(medicamentId, lotId);
        return ResponseEntity.noContent().build();
    }
}
