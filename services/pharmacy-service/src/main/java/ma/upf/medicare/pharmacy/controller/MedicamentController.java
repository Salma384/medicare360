package ma.upf.medicare.pharmacy.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import ma.upf.medicare.pharmacy.dto.request.MedicamentRequest;
import ma.upf.medicare.pharmacy.dto.response.MedicamentResponse;
import ma.upf.medicare.pharmacy.dto.response.PageResponse;
import ma.upf.medicare.pharmacy.dto.response.StockDisponibleResponse;
import ma.upf.medicare.pharmacy.service.DelivranceService;
import ma.upf.medicare.pharmacy.service.MedicamentService;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.Set;

@RestController
@RequestMapping("/api/v1/medicaments")
@Validated
@Tag(name = "Médicaments", description = "Catalogue des médicaments et stock physique total")
public class MedicamentController {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
        "id",
        "code",
        "nom",
        "dosage",
        "forme",
        "prixUnitaire",
        "seuilAlerte"
    );

    private final MedicamentService medicamentService;
    private final DelivranceService delivranceService;

    public MedicamentController(MedicamentService medicamentService, DelivranceService delivranceService) {
        this.medicamentService = medicamentService;
        this.delivranceService = delivranceService;
    }

    @PostMapping
    @Operation(summary = "Créer un médicament")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Médicament créé; Location contient son URI"),
        @ApiResponse(responseCode = "400", description = "Corps invalide"),
        @ApiResponse(responseCode = "405", description = "Méthode HTTP non autorisée"),
        @ApiResponse(responseCode = "415", description = "Type de contenu non supporté"),
        @ApiResponse(responseCode = "409", description = "Code déjà utilisé")
    })
    public ResponseEntity<MedicamentResponse> creerMedicament(@Valid @RequestBody MedicamentRequest request) {
        MedicamentResponse created = medicamentService.creerMedicament(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
            .path("/{id}")
            .buildAndExpand(created.id())
            .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping
    @Operation(summary = "Lister et rechercher des médicaments avec pagination")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Page de médicaments; stock physique calculé"),
        @ApiResponse(responseCode = "400", description = "Paramètres de pagination ou tri invalides")
    })
    public ResponseEntity<PageResponse<MedicamentResponse>> listerMedicaments(
            @Parameter(description = "Recherche facultative, insensible à la casse, dans le nom", example = "para")
            @RequestParam(required = false) String recherche,
            @Parameter(description = "Index de page, à partir de 0", example = "0")
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "Le numéro de page doit être positif ou nul.") int page,
            @Parameter(description = "Nombre d’éléments par page (1 à 100)", example = "20")
            @RequestParam(defaultValue = "20") @Min(value = 1, message = "La taille de la page doit être au moins 1.") @Max(value = 100, message = "La taille de la page ne doit pas dépasser 100.") int size,
            @Parameter(description = "Propriété autorisée: id, code, nom, dosage, forme, prixUnitaire ou seuilAlerte", example = "id")
            @RequestParam(defaultValue = "id") String sortBy,
            @Parameter(description = "Direction asc ou desc", example = "asc")
            @RequestParam(defaultValue = "asc") String direction) {
        if (!ALLOWED_SORT_FIELDS.contains(sortBy)) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Propriété de tri non autorisée : " + sortBy
            );
        }

        Sort.Direction sortDirection;
        try {
            sortDirection = Sort.Direction.fromString(direction);
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Direction de tri invalide : " + direction
            );
        }

        Sort sort = Sort.by(sortDirection, sortBy);
        if (!"id".equals(sortBy)) {
            sort = sort.and(Sort.by(sortDirection, "id"));
        }
        Pageable pageable = PageRequest.of(page, size, sort);
        return ResponseEntity.ok(PageResponse.from(medicamentService.listerMedicaments(recherche, pageable)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter un médicament par identifiant")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Médicament trouvé"),
        @ApiResponse(responseCode = "400", description = "Identifiant invalide"),
        @ApiResponse(responseCode = "404", description = "Médicament introuvable")
    })
    public ResponseEntity<MedicamentResponse> obtenirMedicament(
            @PathVariable @Positive(message = "L'identifiant du médicament doit être positif.") Long id) {
        return ResponseEntity.ok(medicamentService.obtenirMedicament(id));
    }

    @GetMapping("/{id}/stock-disponible")
    @Operation(summary = "Consulter le stock disponible et délivrable d'un médicament")
    public ResponseEntity<StockDisponibleResponse> obtenirStockDisponible(
            @PathVariable @Positive(message = "L'identifiant du médicament doit être positif.") Long id) {
        MedicamentResponse med = medicamentService.obtenirMedicament(id);
        long stockDelivrable = delivranceService.calculerStockDisponible(id);
        return ResponseEntity.ok(new StockDisponibleResponse(
            med.id(),
            med.stockTotal(),
            stockDelivrable,
            med.seuilAlerte(),
            java.time.LocalDate.now()
        ));
    }

    @GetMapping("/code/{code}")
    @Operation(summary = "Consulter un médicament par code")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Médicament trouvé"),
        @ApiResponse(responseCode = "400", description = "Code invalide"),
        @ApiResponse(responseCode = "404", description = "Médicament introuvable")
    })
    public ResponseEntity<MedicamentResponse> obtenirMedicamentParCode(
            @PathVariable @NotBlank(message = "Le code du médicament est obligatoire.") String code) {
        return ResponseEntity.ok(medicamentService.obtenirMedicamentParCode(code));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier un médicament")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Médicament modifié"),
        @ApiResponse(responseCode = "400", description = "Identifiant ou corps invalide"),
        @ApiResponse(responseCode = "404", description = "Médicament introuvable"),
        @ApiResponse(responseCode = "415", description = "Type de contenu non supporté"),
        @ApiResponse(responseCode = "409", description = "Code déjà utilisé")
    })
    public ResponseEntity<MedicamentResponse> modifierMedicament(
            @PathVariable @Positive(message = "L'identifiant du médicament doit être positif.") Long id,
            @Valid @RequestBody MedicamentRequest request) {
        return ResponseEntity.ok(medicamentService.modifierMedicament(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer un médicament sans lots")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Médicament supprimé sans corps"),
        @ApiResponse(responseCode = "400", description = "Identifiant invalide"),
        @ApiResponse(responseCode = "404", description = "Médicament introuvable"),
        @ApiResponse(responseCode = "409", description = "Médicament possédant des lots")
    })
    public ResponseEntity<Void> supprimerMedicament(
            @PathVariable @Positive(message = "L'identifiant du médicament doit être positif.") Long id) {
        medicamentService.supprimerMedicament(id);
        return ResponseEntity.noContent().build();
    }
}
