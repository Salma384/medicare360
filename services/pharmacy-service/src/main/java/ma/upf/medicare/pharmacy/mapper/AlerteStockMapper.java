package ma.upf.medicare.pharmacy.mapper;

import ma.upf.medicare.pharmacy.dto.response.AlerteStockResponse;
import ma.upf.medicare.pharmacy.entity.AlerteStock;
import org.springframework.stereotype.Component;

@Component
public class AlerteStockMapper {

    public AlerteStockResponse toResponse(AlerteStock entity) {
        if (entity == null) {
            return null;
        }
        return new AlerteStockResponse(
            entity.getId(),
            entity.getType(),
            entity.getStatut(),
            entity.getMedicament().getId(),
            entity.getMedicament().getCode(),
            entity.getMedicament().getNom(),
            entity.getLot() != null ? entity.getLot().getId() : null,
            entity.getLot() != null ? entity.getLot().getNumeroLot() : null,
            entity.getStockConstate(),
            entity.getSeuilAlerte(),
            entity.getMessage(),
            entity.getDateExpiration(),
            entity.getDateCreation(),
            entity.getDateDerniereDetection(),
            entity.getDateTraitement()
        );
    }
}
