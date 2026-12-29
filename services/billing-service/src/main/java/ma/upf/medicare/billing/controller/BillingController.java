package ma.upf.medicare.billing.controller;

import ma.upf.medicare.billing.entity.Facture;
import ma.upf.medicare.billing.enums.StatutFacture;
import ma.upf.medicare.billing.repository.FactureRepository;
import ma.upf.medicare.billing.service.FacturePdfService;
import ma.upf.medicare.billing.service.FactureService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/v1/factures")
public class BillingController {

    private final FactureService factureService;
    private final FactureRepository factureRepository;
    private final FacturePdfService pdfService;

    public BillingController(
            FactureService factureService,
            FactureRepository factureRepository,
            FacturePdfService pdfService) {
        this.factureService = factureService;
        this.factureRepository = factureRepository;
        this.pdfService = pdfService;
    }

    @GetMapping
    public ResponseEntity<Page<Facture>> lister(Pageable pageable) {
        return ResponseEntity.ok(factureService.lister(pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Facture> consulter(@PathVariable Long id) {
        return factureRepository.findById(id)
            .map(ResponseEntity::ok)
            .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/patient/{referencePatient}")
    public ResponseEntity<Page<Facture>> listerParPatient(@PathVariable String referencePatient, Pageable pageable) {
        return ResponseEntity.ok(factureRepository.findByReferencePatient(referencePatient, pageable));
    }

    @GetMapping("/en-attente-mutuelle")
    public ResponseEntity<List<Facture>> listerEnAttenteMutuelle() {
        return ResponseEntity.ok(factureRepository.findByStatut(StatutFacture.EN_ATTENTE_MUTUELLE));
    }

    @GetMapping("/impayees")
    public ResponseEntity<List<Facture>> listerImpayees() {
        return ResponseEntity.ok(factureRepository.findByStatut(StatutFacture.EMISE));
    }

    @GetMapping(value = "/{id}/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> telechargerPdf(@PathVariable Long id) {
        Facture f = factureRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Facture introuvable : " + id));
        byte[] pdf = pdfService.genererPdf(f);
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=facture-" + id + ".pdf")
            .contentType(MediaType.APPLICATION_PDF)
            .body(pdf);
    }

    @PostMapping("/{id}/paiements")
    public ResponseEntity<Facture> payer(@PathVariable Long id, @RequestParam BigDecimal montant) {
        return ResponseEntity.ok(factureService.enregistrerPaiement(id, montant));
    }
}
