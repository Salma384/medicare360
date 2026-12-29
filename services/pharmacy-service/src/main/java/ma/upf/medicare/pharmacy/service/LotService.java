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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class LotService {

    private final LotRepository lotRepository;
    private final MedicamentRepository medicamentRepository;
    private final LotMapper lotMapper;

    public LotService(
            LotRepository lotRepository,
            MedicamentRepository medicamentRepository,
            LotMapper lotMapper) {
        this.lotRepository = lotRepository;
        this.medicamentRepository = medicamentRepository;
        this.lotMapper = lotMapper;
    }

    @Transactional
    public LotResponse ajouterLot(Long medicamentId, LotRequest request) {
        Medicament medicament = verifierMedicamentExiste(medicamentId);

        if (lotRepository.existsByMedicamentIdAndNumeroLot(medicamentId, request.numeroLot())) {
            throw new DuplicateResourceException("Un lot avec ce numéro existe déjà pour ce médicament.");
        }

        Lot lot = lotMapper.toEntity(request, medicament);
        Lot saved = lotRepository.save(lot);
        return lotMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public LotResponse obtenirLot(Long medicamentId, Long lotId) {
        verifierMedicamentExiste(medicamentId);
        Lot lot = verifierLotAppartientAuMedicament(medicamentId, lotId);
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
        verifierMedicamentExiste(medicamentId);
        Lot lot = verifierLotAppartientAuMedicament(medicamentId, lotId);

        if (lotRepository.existsByMedicamentIdAndNumeroLotAndIdNot(medicamentId, request.numeroLot(), lotId)) {
            throw new DuplicateResourceException("Un autre lot avec ce numéro existe déjà pour ce médicament.");
        }

        lotMapper.updateEntity(lot, request);
        Lot saved = lotRepository.save(lot);
        return lotMapper.toResponse(saved);
    }

    /**
     * Suppression physique provisoire d'un lot épuisé (quantité == 0) pour F-15,
     * à encadrer dans F-18 pour préserver l'historique.
     */
    @Transactional
    public void supprimerLot(Long medicamentId, Long lotId) {
        verifierMedicamentExiste(medicamentId);
        Lot lot = verifierLotAppartientAuMedicament(medicamentId, lotId);

        if (lot.getQuantite() > 0) {
            throw new BusinessException("Impossible de supprimer un lot contenant encore du stock.");
        }

        lotRepository.delete(lot);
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
