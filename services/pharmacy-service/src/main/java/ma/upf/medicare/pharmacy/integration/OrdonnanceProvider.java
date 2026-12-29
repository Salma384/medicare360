package ma.upf.medicare.pharmacy.integration;

import java.util.List;
import java.util.Optional;

/** Lecture seule du contrat de prescription E1. Aucun endpoint d'ordonnance n'est implémenté ici. */
public interface OrdonnanceProvider {
 Optional<Ordonnance> trouverParReference(String reference);
 record Ordonnance(String reference,String patientId,String statut,List<LignePrescrite> lignes) {}
 record LignePrescrite(Long medicamentId,int quantite) {}
}
