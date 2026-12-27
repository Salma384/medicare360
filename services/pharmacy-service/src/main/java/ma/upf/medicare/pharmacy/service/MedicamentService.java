package ma.upf.medicare.pharmacy.service;

import ma.upf.medicare.pharmacy.dto.request.MedicamentRequest;
import ma.upf.medicare.pharmacy.dto.response.MedicamentResponse;
import ma.upf.medicare.pharmacy.entity.Medicament;
import ma.upf.medicare.pharmacy.exception.BusinessException;
import ma.upf.medicare.pharmacy.exception.DuplicateResourceException;
import ma.upf.medicare.pharmacy.exception.ResourceNotFoundException;
import ma.upf.medicare.pharmacy.mapper.MedicamentMapper;
import ma.upf.medicare.pharmacy.repository.LotRepository;
import ma.upf.medicare.pharmacy.repository.MedicamentRepository;
import ma.upf.medicare.pharmacy.repository.MouvementStockRepository;
import ma.upf.medicare.pharmacy.repository.AlerteStockRepository;
import ma.upf.medicare.pharmacy.repository.PropositionCommandeRepository;
import ma.upf.medicare.pharmacy.repository.DelivranceRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class MedicamentService {

    private final MedicamentRepository medicamentRepository;
    private final LotRepository lotRepository;
    private final MedicamentMapper medicamentMapper;
    private final MouvementStockRepository mouvements;
    private final AlerteStockRepository alertes;
    private final PropositionCommandeRepository propositions;
    private final DelivranceRepository delivrances;
    private final AlerteService alerteService;

    public MedicamentService(
            MedicamentRepository medicamentRepository,
            LotRepository lotRepository,
            MedicamentMapper medicamentMapper, MouvementStockRepository mouvements,
            AlerteStockRepository alertes, PropositionCommandeRepository propositions,
            DelivranceRepository delivrances, AlerteService alerteService) {
        this.medicamentRepository = medicamentRepository;
        this.lotRepository = lotRepository;
        this.medicamentMapper = medicamentMapper;
        this.mouvements=mouvements; this.alertes=alertes; this.propositions=propositions; this.delivrances=delivrances; this.alerteService=alerteService;
    }

    @Transactional
    public MedicamentResponse creerMedicament(MedicamentRequest request) {
        if (medicamentRepository.existsByCode(request.code())) {
            throw new DuplicateResourceException("Un médicament avec ce code existe déjà.");
        }
        Medicament medicament = medicamentMapper.toEntity(request);
        Medicament saved = medicamentRepository.save(medicament);
        return medicamentMapper.toResponse(saved, 0L);
    }

    @Transactional(readOnly = true)
    public MedicamentResponse obtenirMedicament(Long id) {
        Medicament medicament = medicamentRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Médicament introuvable avec l'id : " + id));
        Long stockTotal = lotRepository.calculerStockTotal(id);
        return medicamentMapper.toResponse(medicament, stockTotal);
    }

    @Transactional(readOnly = true)
    public MedicamentResponse obtenirMedicamentParCode(String code) {
        Medicament medicament = medicamentRepository.findByCode(code)
            .orElseThrow(() -> new ResourceNotFoundException("Médicament introuvable avec le code : " + code));
        Long stockTotal = lotRepository.calculerStockTotal(medicament.getId());
        return medicamentMapper.toResponse(medicament, stockTotal);
    }

    @Transactional(readOnly = true)
    public Page<MedicamentResponse> listerMedicaments(String recherche, Pageable pageable) {
        Page<Medicament> page = (recherche == null || recherche.isBlank())
            ? medicamentRepository.findAll(pageable)
            : medicamentRepository.findByNomContainingIgnoreCase(recherche.trim(), pageable);

        List<Long> ids = page.getContent().stream()
            .map(Medicament::getId)
            .toList();

        Map<Long, Long> stocksParMedicament = new HashMap<>();
        if (!ids.isEmpty()) {
            for (Object[] row : lotRepository.calculerStocksParMedicaments(ids)) {
                Long medId = (Long) row[0];
                Long total = ((Number) row[1]).longValue();
                stocksParMedicament.put(medId, total);
            }
        }

        return page.map(medicament ->
            medicamentMapper.toResponse(medicament, stocksParMedicament.getOrDefault(medicament.getId(), 0L))
        );
    }

    @Transactional
    public MedicamentResponse modifierMedicament(Long id, MedicamentRequest request) {
        Medicament medicament = medicamentRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Médicament introuvable avec l'id : " + id));

        if (medicamentRepository.existsByCodeAndIdNot(request.code(), id)) {
            throw new DuplicateResourceException("Un autre médicament utilise déjà ce code.");
        }

        Integer ancienSeuil=medicament.getSeuilAlerte();
        medicamentMapper.updateEntity(medicament, request);
        if(!ancienSeuil.equals(medicament.getSeuilAlerte())) alerteService.reevaluerStock(id);
        Medicament saved = medicamentRepository.save(medicament);
        Long stockTotal = lotRepository.calculerStockTotal(id);
        return medicamentMapper.toResponse(saved, stockTotal);
    }

    /**
     * Suppression physique provisoire pour F-15 (à réévaluer avec la traçabilité F-18).
     */
    @Transactional
    public void supprimerMedicament(Long id) {
        Medicament medicament = medicamentRepository.findByIdForUpdate(id)
            .orElseThrow(() -> new ResourceNotFoundException("Médicament introuvable avec l'id : " + id));

        if (lotRepository.existsByMedicamentId(id)) {
            throw new BusinessException("Impossible de supprimer un médicament possédant des lots.");
        }

        if (mouvements.existsByMedicamentId(id) || alertes.existsByMedicamentId(id)
                || propositions.existsByMedicamentId(id) || delivrances.existsLigneForMedicament(id)) {
            throw new BusinessException("Impossible de supprimer un médicament avec un historique protégé.");
        }
        medicamentRepository.delete(medicament);
    }
}

