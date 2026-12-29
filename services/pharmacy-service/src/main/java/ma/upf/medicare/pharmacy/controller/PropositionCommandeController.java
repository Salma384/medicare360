package ma.upf.medicare.pharmacy.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import ma.upf.medicare.pharmacy.dto.response.PageResponse;
import ma.upf.medicare.pharmacy.dto.response.PropositionCommandeResponse;
import ma.upf.medicare.pharmacy.exception.ResourceNotFoundException;
import ma.upf.medicare.pharmacy.mapper.PropositionCommandeMapper;
import ma.upf.medicare.pharmacy.repository.PropositionCommandeRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/propositions-commandes")
@Tag(name = "Propositions de commande fournisseur (RM-04)", description = "Consultation des propositions de commande générées")
public class PropositionCommandeController {

    private final PropositionCommandeRepository propositionRepository;
    private final PropositionCommandeMapper propositionMapper;

    public PropositionCommandeController(
            PropositionCommandeRepository propositionRepository,
            PropositionCommandeMapper propositionMapper) {
        this.propositionRepository = propositionRepository;
        this.propositionMapper = propositionMapper;
    }

    @GetMapping
    @Operation(summary = "Lister les propositions de commande (paginé)")
    public ResponseEntity<PageResponse<PropositionCommandeResponse>> lister(
            @PageableDefault(size = 20) Pageable pageable) {
        Page<PropositionCommandeResponse> page = propositionRepository.findAll(pageable).map(propositionMapper::toResponse);
        return ResponseEntity.ok(PageResponse.from(page));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter une proposition de commande par ID")
    public ResponseEntity<PropositionCommandeResponse> consulter(@PathVariable Long id) {
        return propositionRepository.findById(id)
            .map(propositionMapper::toResponse)
            .map(ResponseEntity::ok)
            .orElseThrow(() -> new ResourceNotFoundException("Proposition de commande introuvable : " + id));
    }
}
