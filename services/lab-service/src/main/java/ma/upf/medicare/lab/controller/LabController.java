package ma.upf.medicare.lab.controller;

import ma.upf.medicare.lab.dto.DemandeAnalyseResponse;
import ma.upf.medicare.lab.dto.ResultatAnalyseResponse;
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

    public LabController(AnalyseService analyseService) {
        this.analyseService = analyseService;
    }

    @GetMapping
    public ResponseEntity<Page<DemandeAnalyseResponse>> lister(Pageable pageable) {
        return ResponseEntity.ok(analyseService.listerDtos(pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<DemandeAnalyseResponse> consulter(@PathVariable Long id) {
        return ResponseEntity.ok(analyseService.consulterDto(id));
    }

    @GetMapping("/patient/{referencePatient}")
    public ResponseEntity<Page<DemandeAnalyseResponse>> listerParPatient(
            @PathVariable String referencePatient, Pageable pageable) {
        return ResponseEntity.ok(analyseService.listerParPatientDtos(referencePatient, pageable));
    }

    @GetMapping("/{id}/resultats")
    public ResponseEntity<List<ResultatAnalyseResponse>> listerResultats(@PathVariable Long id) {
        return ResponseEntity.ok(analyseService.listerResultatsDtos(id));
    }

    @PostMapping("/{id}/prelevement")
    public ResponseEntity<DemandeAnalyseResponse> prelever(@PathVariable Long id) {
        return ResponseEntity.ok(analyseService.preleverDto(id));
    }

    @PostMapping("/{id}/demarrer")
    public ResponseEntity<DemandeAnalyseResponse> demarrer(@PathVariable Long id) {
        return ResponseEntity.ok(analyseService.demarrerAnalyseDto(id));
    }

    @PostMapping("/{id}/resultats")
    public ResponseEntity<ResultatAnalyseResponse> saisirResultat(
            @PathVariable Long id,
            @RequestParam String codeParametre,
            @RequestParam BigDecimal valeur,
            @RequestParam String unite,
            @RequestParam(required = false) BigDecimal normalMin,
            @RequestParam(required = false) BigDecimal normalMax,
            @RequestParam(required = false) BigDecimal critiqueMin,
            @RequestParam(required = false) BigDecimal critiqueMax,
            @RequestParam(required = false) String commentaire) {
        return ResponseEntity.ok(analyseService.saisirResultatDto(
            id, codeParametre, valeur, unite, normalMin, normalMax, critiqueMin, critiqueMax, commentaire));
    }

    @PostMapping("/{id}/valider")
    public ResponseEntity<DemandeAnalyseResponse> valider(@PathVariable Long id) {
        return ResponseEntity.ok(analyseService.validerDto(id));
    }

    @PostMapping("/{id}/transmettre")
    public ResponseEntity<DemandeAnalyseResponse> transmettre(@PathVariable Long id) {
        return ResponseEntity.ok(analyseService.marquerTransmiseDto(id));
    }
}
