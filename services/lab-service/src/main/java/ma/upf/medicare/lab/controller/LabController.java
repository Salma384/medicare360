package ma.upf.medicare.lab.controller;

import ma.upf.medicare.lab.entity.DemandeAnalyse;
import ma.upf.medicare.lab.entity.ResultatAnalyse;
import ma.upf.medicare.lab.repository.DemandeAnalyseRepository;
import ma.upf.medicare.lab.service.AnalyseService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/v1/analyses")
public class LabController {

    private final AnalyseService analyseService;
    private final DemandeAnalyseRepository demandeRepository;

    public LabController(AnalyseService analyseService, DemandeAnalyseRepository demandeRepository) {
        this.analyseService = analyseService;
        this.demandeRepository = demandeRepository;
    }

    @GetMapping
    public ResponseEntity<Page<DemandeAnalyse>> lister(Pageable pageable) {
        return ResponseEntity.ok(analyseService.lister(pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<DemandeAnalyse> consulter(@PathVariable Long id) {
        return ResponseEntity.ok(analyseService.consulter(id));
    }

    @GetMapping("/patient/{referencePatient}")
    public ResponseEntity<Page<DemandeAnalyse>> listerParPatient(@PathVariable String referencePatient, Pageable pageable) {
        return ResponseEntity.ok(demandeRepository.findByReferencePatient(referencePatient, pageable));
    }

    @GetMapping("/{id}/resultats")
    public ResponseEntity<List<ResultatAnalyse>> listerResultats(@PathVariable Long id) {
        return ResponseEntity.ok(analyseService.consulter(id).getResultats());
    }

    @PostMapping("/{id}/prelevement")
    public ResponseEntity<DemandeAnalyse> prelever(@PathVariable Long id) {
        return ResponseEntity.ok(analyseService.prelever(id));
    }

    @PostMapping("/{id}/demarrer")
    public ResponseEntity<DemandeAnalyse> demarrer(@PathVariable Long id) {
        return ResponseEntity.ok(analyseService.demarrerAnalyse(id));
    }

    @PostMapping("/{id}/resultats")
    public ResponseEntity<ResultatAnalyse> saisirResultat(
            @PathVariable Long id,
            @RequestParam String codeParametre,
            @RequestParam BigDecimal valeur,
            @RequestParam String unite,
            @RequestParam(required = false) BigDecimal normalMin,
            @RequestParam(required = false) BigDecimal normalMax,
            @RequestParam(required = false) BigDecimal critiqueMin,
            @RequestParam(required = false) BigDecimal critiqueMax,
            @RequestParam(required = false) String commentaire) {
        return ResponseEntity.ok(analyseService.saisirResultat(
            id, codeParametre, valeur, unite, normalMin, normalMax, critiqueMin, critiqueMax, commentaire));
    }

    @PostMapping("/{id}/valider")
    public ResponseEntity<DemandeAnalyse> valider(@PathVariable Long id) {
        return ResponseEntity.ok(analyseService.valider(id));
    }

    @PostMapping("/{id}/transmettre")
    public ResponseEntity<DemandeAnalyse> transmettre(@PathVariable Long id) {
        return ResponseEntity.ok(analyseService.marquerTransmise(id));
    }
}
