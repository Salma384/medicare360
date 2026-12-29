package ma.upf.medicare.pharmacy.mapper;

import ma.upf.medicare.pharmacy.dto.response.PropositionCommandeResponse;
import ma.upf.medicare.pharmacy.entity.PropositionCommandeFournisseur;
import org.springframework.stereotype.Component;

@Component
public class PropositionCommandeMapper {

    public PropositionCommandeResponse toResponse(PropositionCommandeFournisseur entity) {
        if (entity == null) {
            return null;
        }
        return new PropositionCommandeResponse(
            entity.getId(),
            entity.getMedicament().getId(),
            entity.getMedicament().getCode(),
            entity.getMedicament().getNom(),
            entity.getAlerte().getId(),
            entity.getQuantiteProposee(),
            entity.getStatut(),
            entity.getDateCreation()
        );
    }
}
