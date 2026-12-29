package ma.upf.medicare.pharmacy.integration;

import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Fournisseur de repli par défaut lorsque le contrat d'intégration E1 (Core Jakarta EE)
 * n'est pas encore raccordé. Refuse toute délivrance non vérifiable.
 */
@Component
public class UnverifiedOrdonnanceProvider implements OrdonnanceProvider {

    @Override
    public Optional<Ordonnance> trouverParReference(String reference) {
        return Optional.empty();
    }
}
