package ma.upf.medicare.pharmacy.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import ma.upf.medicare.pharmacy.dto.request.DelivranceRequest;
import ma.upf.medicare.pharmacy.dto.response.DelivranceResponse;
import ma.upf.medicare.pharmacy.dto.response.PageResponse;
import ma.upf.medicare.pharmacy.entity.Delivrance;
import ma.upf.medicare.pharmacy.mapper.DelivranceMapper;
import ma.upf.medicare.pharmacy.repository.DelivranceRepository;
import ma.upf.medicare.pharmacy.service.DelivranceService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("/api/v1/delivrances")
@Tag(name = "Délivrances (F-16)", description = "Délivrance d'ordonnances selon l'algorithme FEFO avec idempotence")
public class DelivranceController {

    private final DelivranceService delivranceService;
    private final DelivranceRepository delivranceRepository;
    private final DelivranceMapper delivranceMapper;

    public DelivranceController(
            DelivranceService delivranceService,
            DelivranceRepository delivranceRepository,
            DelivranceMapper delivranceMapper) {
        this.delivranceService = delivranceService;
        this.delivranceRepository = delivranceRepository;
        this.delivranceMapper = delivranceMapper;
    }

    @PostMapping
    @Operation(summary = "Délivrer une ordonnance (FEFO)", description = "Exécute une délivrance FEFO idempotente. Retourne 201 pour une création, 200 pour un rejeu idempotent.")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Délivrance créée"),
        @ApiResponse(responseCode = "200", description = "Rejeu idempotent réussi"),
        @ApiResponse(responseCode = "400", description = "Requête invalide ou stock insuffisant"),
        @ApiResponse(responseCode = "404", description = "Ordonnance ou médicament introuvable"),
        @ApiResponse(responseCode = "409", description = "Conflit d'idempotence ou ordonnance déjà délivrée")
    })
    public ResponseEntity<DelivranceResponse> delivrer(
            @Parameter(description = "Clé d'idempotence unique pour la requête", required = true)
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody DelivranceRequest request) {

        boolean dejaExistante = delivranceRepository.findByCleIdempotence(idempotencyKey).isPresent();
        Delivrance delivrance = delivranceService.delivrerOrdonnance(request.referenceOrdonnance(), idempotencyKey);
        DelivranceResponse response = delivranceMapper.toResponse(delivrance);

        if (dejaExistante) {
            return ResponseEntity.ok(response);
        }
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
            .path("/{id}")
            .buildAndExpand(delivrance.getId())
            .toUri();
        return ResponseEntity.created(location).body(response);
    }

    @GetMapping
    @Operation(summary = "Lister les délivrances (paginé)")
    public ResponseEntity<PageResponse<DelivranceResponse>> lister(
            @PageableDefault(size = 20) Pageable pageable) {
        Page<DelivranceResponse> page = delivranceService.lister(pageable).map(delivranceMapper::toResponse);
        return ResponseEntity.ok(PageResponse.from(page));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter une délivrance par ID")
    public ResponseEntity<DelivranceResponse> consulter(@PathVariable Long id) {
        return ResponseEntity.ok(delivranceMapper.toResponse(delivranceService.consulter(id)));
    }

    @GetMapping("/ordonnance/{reference}")
    @Operation(summary = "Rechercher une délivrance par référence d'ordonnance")
    public ResponseEntity<DelivranceResponse> rechercherParOrdonnance(@PathVariable String reference) {
        return ResponseEntity.ok(delivranceMapper.toResponse(delivranceService.rechercherParOrdonnance(reference)));
    }
}
