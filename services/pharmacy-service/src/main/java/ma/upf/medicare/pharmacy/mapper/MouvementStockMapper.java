package ma.upf.medicare.pharmacy.mapper;

import ma.upf.medicare.pharmacy.dto.response.MouvementStockResponse;
import ma.upf.medicare.pharmacy.entity.MouvementStock;
import org.springframework.stereotype.Component;

@Component
public class MouvementStockMapper {

    public MouvementStockResponse toResponse(MouvementStock entity) {
        if (entity == null) {
            return null;
        }
        return new MouvementStockResponse(
            entity.getId(),
            entity.getMedicament().getId(),
            entity.getMedicament().getCode(),
            entity.getLot().getId(),
            entity.getLot().getNumeroLot(),
            entity.getType(),
            entity.getQuantite(),
            entity.getQuantiteAvant(),
            entity.getQuantiteApres(),
            entity.getMotif(),
            entity.getReferenceOperation(),
            entity.getReferenceDelivrance(),
            entity.getOperateur(),
            entity.getDateMouvement()
        );
    }
}
