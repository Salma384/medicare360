package ma.upf.medicare.pharmacy.service;

import ma.upf.medicare.pharmacy.entity.*;
import ma.upf.medicare.pharmacy.enums.TypeMouvement;
import ma.upf.medicare.pharmacy.exception.BusinessException;
import ma.upf.medicare.pharmacy.exception.ResourceNotFoundException;
import ma.upf.medicare.pharmacy.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;

@Service
public class StockMovementService {
 private final MedicamentRepository medicaments; private final LotRepository lots; private final MouvementStockRepository mouvements; private final Clock clock; private final AlerteService alertes;
 @Autowired public StockMovementService(MedicamentRepository medicaments,LotRepository lots,MouvementStockRepository mouvements,AlerteService alertes){this(medicaments,lots,mouvements,alertes,Clock.systemUTC());}
 StockMovementService(MedicamentRepository medicaments,LotRepository lots,MouvementStockRepository mouvements,AlerteService alertes,Clock clock){this.medicaments=medicaments;this.lots=lots;this.mouvements=mouvements;this.alertes=alertes;this.clock=clock;}
 @Transactional public MouvementStock enregistrerEntree(Long medicamentId,Long lotId,int quantite,String motif,String referenceOperation){if(quantite<=0)throw new BusinessException("La quantité d'entrée doit être strictement positive.");verifierTexte(referenceOperation,"La référence d'opération est obligatoire.");Medicament m=verrouillerMedicament(medicamentId);Lot l=verrouillerLot(medicamentId,lotId);int avant=l.getQuantite();int apres=additionner(avant,quantite);l.setQuantite(apres);MouvementStock mouvement=mouvements.save(new MouvementStock(m,l,TypeMouvement.ENTREE,quantite,avant,apres,motif,referenceOperation,null,null));alertes.reevaluerStock(medicamentId);alertes.reevaluerAlertesLot(lotId);return mouvement;}
 @Transactional public MouvementStock enregistrerAjustement(Long medicamentId,Long lotId,int quantiteFinale,String motif,String referenceOperation){if(quantiteFinale<0)throw new BusinessException("La quantité finale ne peut pas être négative.");verifierTexte(motif,"Le motif d'ajustement est obligatoire.");verifierTexte(referenceOperation,"La référence d'opération est obligatoire.");Medicament m=verrouillerMedicament(medicamentId);Lot l=verrouillerLot(medicamentId,lotId);int avant=l.getQuantite();if(avant==quantiteFinale)return null;int delta=Math.subtractExact(quantiteFinale,avant);l.setQuantite(quantiteFinale);MouvementStock mouvement=mouvements.save(new MouvementStock(m,l,TypeMouvement.AJUSTEMENT,Math.abs(delta),avant,quantiteFinale,motif,referenceOperation,null,null));alertes.reevaluerStock(medicamentId);alertes.reevaluerAlertesLot(lotId);return mouvement;}
 @Transactional public MouvementStock enregistrerSortieInterne(Long medicamentId,Long lotId,int quantite,String referenceOperation,Delivrance delivrance){if(!org.springframework.transaction.support.TransactionSynchronizationManager.isActualTransactionActive())throw new IllegalStateException("La sortie doit participer à une transaction de délivrance.");if(delivrance==null)throw new BusinessException("Une sortie doit être associée à une délivrance.");if(quantite<=0)throw new BusinessException("La quantité de sortie doit être strictement positive.");verifierTexte(referenceOperation,"La référence d'opération est obligatoire.");Medicament m=verrouillerMedicament(medicamentId);Lot l=verrouillerLot(medicamentId,lotId);if(!l.getDateExpiration().isAfter(LocalDate.now(clock)))throw new BusinessException("Un lot périmé ou expirant aujourd'hui ne peut pas être délivré.");int avant=l.getQuantite();if(avant<quantite)throw new BusinessException("Stock insuffisant dans le lot.");int apres=avant-quantite;l.setQuantite(apres);return mouvements.save(new MouvementStock(m,l,TypeMouvement.SORTIE,quantite,avant,apres,"Délivrance",referenceOperation,delivrance.getReferenceOrdonnance(),null));}
 @Transactional public MouvementStock enregistrerStockInitial(Long medicamentId,Long lotId,int quantite,String referenceOperation){return enregistrerEntree(medicamentId,lotId,quantite,"Stock initial",referenceOperation);}
 @Transactional(readOnly=true) public MouvementStock consulterMouvement(Long id){return mouvements.findById(id).orElseThrow(()->new ResourceNotFoundException("Mouvement introuvable : "+id));}
 @Transactional(readOnly=true) public Page<MouvementStock> rechercherMouvements(Long medicamentId,Long lotId,TypeMouvement type,Instant debut,Instant fin,String referenceOperation,Pageable pageable){return mouvements.rechercher(medicamentId,lotId,type,debut,fin,referenceOperation,pageable);}
 private Medicament verrouillerMedicament(Long id){return medicaments.findByIdForUpdate(id).orElseThrow(()->new ResourceNotFoundException("Médicament introuvable : "+id));}
 private Lot verrouillerLot(Long medicamentId,Long lotId){return lots.findByIdAndMedicamentIdForUpdate(lotId,medicamentId).orElseThrow(()->new ResourceNotFoundException("Lot introuvable pour ce médicament."));}
 private static int additionner(int a,int b){try{return Math.addExact(a,b);}catch(ArithmeticException e){throw new BusinessException("Dépassement de capacité de quantité.",e);}}
 private static void verifierTexte(String v,String message){if(v==null||v.isBlank())throw new BusinessException(message);}
}
