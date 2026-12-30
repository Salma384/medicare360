package ma.upf.medicare.pharmacy.dto.response;

import java.time.Instant;

public record PropositionCommandeResponse(
    Long id,
    Long medicamentId,
    String medicamentCode,
    String medicamentNom,
    Long alerteId,
    Integer quantiteProposee,
    String statut,
    Instant dateCreation
) {}
