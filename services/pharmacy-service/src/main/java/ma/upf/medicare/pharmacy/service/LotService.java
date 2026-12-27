package ma.upf.medicare.pharmacy.service;

import ma.upf.medicare.pharmacy.dto.request.LotRequest;
import ma.upf.medicare.pharmacy.dto.response.LotResponse;
import ma.upf.medicare.pharmacy.entity.Lot;
import ma.upf.medicare.pharmacy.entity.Medicament;
import ma.upf.medicare.pharmacy.exception.BusinessException;
import ma.upf.medicare.pharmacy.exception.DuplicateResourceException;
import ma.upf.medicare.pharmacy.exception.ResourceNotFoundException;
import ma.upf.medicare.pharmacy.mapper.LotMapper;
import ma.upf.medicare.pharmacy.repository.LotRepository;
import ma.upf.medicare.pharmacy.repository.MedicamentRepository;
import ma.upf.medicare.pharmacy.repository.MouvementStockRepository;
import ma.upf.medicare.pharmacy.repository.AlerteStockRepository;
import ma.upf.medicare.pharmacy.repository.DelivranceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class LotService {

    private final LotRepository lotRepository;
    private final MedicamentRepository medicamentRepository;
    private final LotMapper lotMapper;
    private final StockMovementService stockMovementService;
    private final MouvementStockRepository mouvementRepository;
    private final AlerteStockRepository alerteRepository;
    private final DelivranceRepository delivranceRepository;
    private final AlerteService alerteService;

    public LotService(
            LotRepository lotRepository,
            MedicamentRepository medicamentRepository,
            LotMapper lotMapper,
            StockMovementService stockMovementService, MouvementStockRepository mouvementRepository,
            AlerteStockRepository alerteRepository, DelivranceRepository delivranceRepository,
            AlerteService alerteService) {
        this.lotRepository = lotRepository;
        this.medicamentRepository = medicamentRepository;
        this.lotMapper = lotMapper;
        this.stockMovementService = stockMovementService;
        this.mouvementRepository=mouvementRepository; this.alerteRepository=alerteRepository; this.delivranceRepository=delivranceRepository;
        this.alerteService=alerteService;
    }

    @Transactional
    public LotResponse ajouterLot(Long medicamentId, LotRequest request) {
        Medicament medicament = medicamentRepository.findByIdForUpdate(medicamentId)
            .orElseThrow(() -> new ResourceNotFoundException("Médicament introuvable avec l'id : " + medicamentId));

        if (lotRepository.existsByMedicamentIdAndNumeroLot(medicamentId, request.numeroLot())) {
            throw new DuplicateResourceException("Un lot avec ce numéro existe déjà pour ce médicament.");
        }

        int quantiteInitiale = request.quantite() != null ? request.quantite() : 0;
        Lot lot = lotMapper.toEntity(request, medicament);
        lot.setQuantite(0);
        Lot saved = lotRepository.save(lot);
        if (quantiteInitiale > 0) {
            stockMovementService.enregistrerStockInitial(medicamentId, saved.getId(), quantiteInitiale, "LOT-INITIAL-" + saved.getId());
        } else {
            alerteService.reevaluerStock(medicamentId);
            alerteService.reevaluerAlertesLot(saved.getId());
        }
        return lotMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public LotResponse obtenirLot(Long medicamentId, Long lotId) {
        verifierMedicamentExiste(medicamentId);
        Lot lot = lotRepository.findByIdAndMedicamentId(lotId, medicamentId)
            .orElseThrow(() -> new ResourceNotFoundException("Lot introuvable pour ce médicament."));
        return lotMapper.toResponse(lot);
    }

    @Transactional(readOnly = true)
    public List<LotResponse> listerLots(Long medicamentId) {
        verifierMedicamentExiste(medicamentId);
        return lotRepository.findByMedicamentId(medicamentId).stream()
            .map(lotMapper::toResponse)
            .toList();
    }

    /**
     * La modification directe de la quantité est provisoire pour F-15 et sera
     * intégrée au mécanisme de mouvements de stock dans F-18 pour la traçabilité.
     */
    @Transactional
    public LotResponse modifierLot(Long medicamentId, Long lotId, LotRequest request) {
        medicamentRepository.findByIdForUpdate(medicamentId)
            .orElseThrow(() -> new ResourceNotFoundException("Médicament introuvable avec l'id : " + medicamentId));
        Lot lot = lotRepository.findByIdAndMedicamentIdForUpdate(lotId, medicamentId)
            .orElseThrow(() -> new ResourceNotFoundException("Lot introuvable pour ce médicament."));

        if (lotRepository.existsByMedicamentIdAndNumeroLotAndIdNot(medicamentId, request.numeroLot(), lotId)) {
            throw new DuplicateResourceException("Un autre lot avec ce numéro existe déjà pour ce médicament.");
        }

        int quantiteAvant=lot.getQuantite();
        var expirationAvant=lot.getDateExpiration();
        lot.setNumeroLot(request.numeroLot());
        lot.setDateExpiration(request.dateExpiration());
        lot.setQuantite(quantiteAvant);
        int nouvelleQuantite = lot.getQuantite();
        nouvelleQuantite=request.quantite();
        lot.setQuantite(quantiteAvant);
        Lot saved = lotRepository.save(lot);
        if (nouvelleQuantite != quantiteAvant) {
            stockMovementService.enregistrerAjustement(medicamentId, lotId, nouvelleQuantite,
                "Ajustement via API F-15 (DTO sans motif)", "F15-LOT-" + lotId + "-" + System.nanoTime());
        } else if (!expirationAvant.equals(request.dateExpiration())) {
            alerteService.reevaluerStock(medicamentId);
            alerteService.reevaluerAlertesLot(lotId);
        }
        return lotMapper.toResponse(saved);
    }

    /**
     * Suppression physique provisoire d'un lot épuisé (quantité == 0) pour F-15,
     * à encadrer dans F-18 pour préserver l'historique.
     */
    @Transactional
    public void supprimerLot(Long medicamentId, Long lotId) {
        medicamentRepository.findByIdForUpdate(medicamentId)
            .orElseThrow(() -> new ResourceNotFoundException("Médicament introuvable avec l'id : " + medicamentId));
        Lot lot = lotRepository.findByIdAndMedicamentIdForUpdate(lotId, medicamentId)
            .orElseThrow(() -> new ResourceNotFoundException("Lot introuvable pour ce médicament."));

        if (lot.getQuantite() > 0 || mouvementRepository.existsByLotId(lotId)
                || delivranceRepository.existsAllocationForLot(lotId) || alerteRepository.existsByLotId(lotId)) {
            throw new BusinessException("Impossible de supprimer un lot avec stock ou historique protégé.");
        }

        lotRepository.delete(lot);
        alerteService.reevaluerStock(medicamentId);
    }

    private Medicament verifierMedicamentExiste(Long medicamentId) {
        return medicamentRepository.findById(medicamentId)
            .orElseThrow(() -> new ResourceNotFoundException("Médicament introuvable avec l'id : " + medicamentId));
    }

    private Lot verifierLotAppartientAuMedicament(Long medicamentId, Long lotId) {
        Lot lot = lotRepository.findById(lotId)
            .orElseThrow(() -> new ResourceNotFoundException("Lot introuvable avec l'id : " + lotId));

        if (!lot.getMedicament().getId().equals(medicamentId)) {
            throw new ResourceNotFoundException("Lot introuvable pour ce médicament.");
        }
        return lot;
    }
}
