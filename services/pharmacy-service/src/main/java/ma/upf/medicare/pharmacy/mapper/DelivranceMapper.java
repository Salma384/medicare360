package ma.upf.medicare.pharmacy.mapper;

import ma.upf.medicare.pharmacy.dto.response.AllocationLotResponse;
import ma.upf.medicare.pharmacy.dto.response.DelivranceResponse;
import ma.upf.medicare.pharmacy.dto.response.LigneDelivranceResponse;
import ma.upf.medicare.pharmacy.entity.AllocationLot;
import ma.upf.medicare.pharmacy.entity.Delivrance;
import ma.upf.medicare.pharmacy.entity.LigneDelivrance;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class DelivranceMapper {

    public DelivranceResponse toResponse(Delivrance entity) {
        if (entity == null) {
            return null;
        }
        List<LigneDelivranceResponse> lignes = entity.getLignes() == null
            ? List.of()
            : entity.getLignes().stream().map(this::toLigneResponse).toList();

        java.math.BigDecimal montantTotal = lignes.stream()
            .map(LigneDelivranceResponse::sousTotal)
            .filter(java.util.Objects::nonNull)
            .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);

        return new DelivranceResponse(
            entity.getId(),
            entity.getReferenceOrdonnance(),
            entity.getCleIdempotence(),
            null,
            null,
            entity.getDateDelivrance(),
            montantTotal,
            lignes
        );
    }

    public LigneDelivranceResponse toLigneResponse(LigneDelivrance ligne) {
        if (ligne == null) {
            return null;
        }
        List<AllocationLotResponse> allocations = ligne.getAllocations() == null
            ? List.of()
            : ligne.getAllocations().stream().map(this::toAllocationResponse).toList();

        return new LigneDelivranceResponse(
            ligne.getId(),
            ligne.getMedicament().getId(),
            ligne.getMedicament().getCode(),
            ligne.getMedicament().getNom(),
            ligne.getQuantiteDemandee(),
            ligne.getQuantiteDelivree(),
            ligne.getPrixUnitaireHistorique(),
            ligne.getMontantLigne(),
            allocations
        );
    }

    public AllocationLotResponse toAllocationResponse(AllocationLot allocation) {
        if (allocation == null) {
            return null;
        }
        return new AllocationLotResponse(
            allocation.getId(),
            allocation.getLot().getId(),
            allocation.getNumeroLotHistorique(),
            allocation.getDateExpirationHistorique(),
            allocation.getQuantitePrelevee()
        );
    }
}
