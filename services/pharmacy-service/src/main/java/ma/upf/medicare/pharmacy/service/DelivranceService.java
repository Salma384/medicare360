package ma.upf.medicare.pharmacy.service;

import ma.upf.medicare.pharmacy.entity.*;
import ma.upf.medicare.pharmacy.exception.BusinessException;
import ma.upf.medicare.pharmacy.exception.ResourceNotFoundException;
import ma.upf.medicare.pharmacy.integration.OrdonnanceProvider;
import ma.upf.medicare.pharmacy.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.*;

@Service
public class DelivranceService {
 private final OrdonnanceProvider provider; private final DelivranceRepository delivrances; private final MedicamentRepository medicaments; private final LotRepository lots; private final StockMovementService stock; private final Clock clock; private final AlerteService alertes;
 @Autowired public DelivranceService(OrdonnanceProvider provider,DelivranceRepository delivrances,MedicamentRepository medicaments,LotRepository lots,StockMovementService stock,AlerteService alertes){this(provider,delivrances,medicaments,lots,stock,alertes,Clock.systemUTC());}
 DelivranceService(OrdonnanceProvider provider,DelivranceRepository delivrances,MedicamentRepository medicaments,LotRepository lots,StockMovementService stock,AlerteService alertes,Clock clock){this.provider=provider;this.delivrances=delivrances;this.medicaments=medicaments;this.lots=lots;this.stock=stock;this.alertes=alertes;this.clock=clock;}

 @Transactional
 public Delivrance delivrerOrdonnance(String referenceOrdonnance,String cleIdempotence){
  texte(referenceOrdonnance,"Référence ordonnance obligatoire.");texte(cleIdempotence,"Clé d'idempotence obligatoire.");
  Optional<Delivrance> parCle=delivrances.findByCleIdempotence(cleIdempotence);
  if(parCle.isPresent()){if(!parCle.get().getReferenceOrdonnance().equals(referenceOrdonnance))throw new BusinessException("Conflit d'idempotence : clé déjà utilisée pour une autre ordonnance.");return delivrances.findWithLignesById(parCle.get().getId()).orElse(parCle.get());}
  if(delivrances.existsByReferenceOrdonnance(referenceOrdonnance))throw new BusinessException("Ordonnance déjà délivrée.");
  OrdonnanceProvider.Ordonnance ordonnance=provider.trouverParReference(referenceOrdonnance).orElseThrow(()->new ResourceNotFoundException("Ordonnance introuvable ou non vérifiable."));
  if(!referenceOrdonnance.equals(ordonnance.reference())||ordonnance.lignes()==null||ordonnance.lignes().isEmpty())throw new BusinessException("Ordonnance invalide ou sans lignes.");
  if(!Set.of("VALIDEE","VALIDÉE","DELIVRABLE","APPROUVEE","APPROUVÉE").contains(ordonnance.statut()==null?"":ordonnance.statut().toUpperCase(Locale.ROOT)))throw new BusinessException("Statut d'ordonnance non délivrable.");
  TreeMap<Long,Integer> demandes=new TreeMap<>();for(var ligne:ordonnance.lignes()){if(ligne.medicamentId()==null||ligne.quantite()<=0)throw new BusinessException("Ligne d'ordonnance invalide.");try{demandes.merge(ligne.medicamentId(),ligne.quantite(),Math::addExact);}catch(ArithmeticException e){throw new BusinessException("Dépassement de quantité prescrite.",e);}}
  // L'appel E1 est terminé avant la prise de verrous stock. Les médicaments sont verrouillés en ordre croissant.
  Map<Long,Medicament> meds=new LinkedHashMap<>();Map<Long,List<Lot>> lotsFefo=new LinkedHashMap<>();LocalDate date=LocalDate.now(clock);
  for(Long id:demandes.keySet()){Medicament m=medicaments.findByIdForUpdate(id).orElseThrow(()->new ResourceNotFoundException("Médicament absent du catalogue : "+id));meds.put(id,m);List<Lot> disponibles=lots.findLotsDisponiblesForUpdate(id,date);long total=disponibles.stream().mapToLong(Lot::getQuantite).sum();if(total<demandes.get(id))throw new BusinessException("Stock délivrable insuffisant pour le médicament "+id);lotsFefo.put(id,disponibles);}
  Delivrance d=new Delivrance(referenceOrdonnance,cleIdempotence,ordonnance.patientId(),null);d=delivrances.saveAndFlush(d);
  Map<Long,Long> stocksAvant=new LinkedHashMap<>();for(Long id:demandes.keySet())stocksAvant.put(id,Optional.ofNullable(lots.calculerStockDisponible(id,date)).orElse(0L));
  for(var demande:demandes.entrySet()){
   Long mid=demande.getKey();int restante=demande.getValue();Medicament med=meds.get(mid);BigDecimal prix=med.getPrixUnitaire();LigneDelivrance ligne=new LigneDelivrance(med,restante,restante,prix);d.ajouterLigne(ligne);
   for(Lot lot:lotsFefo.get(mid)){if(restante==0)break;int prise=Math.min(restante,lot.getQuantite());AllocationLot allocation=new AllocationLot(ligne,lot,prise);ligne.ajouterAllocation(allocation);stock.enregistrerSortieInterne(mid,lot.getId(),prise,cleIdempotence,d);restante-=prise;}
  }
  try{d=delivrances.saveAndFlush(d);for(Long id:demandes.keySet()){long apres=Optional.ofNullable(lots.calculerStockDisponible(id,date)).orElse(0L);alertes.detecterFranchissementSeuil(id,stocksAvant.get(id),apres,d.getReferenceOrdonnance());}return d;}catch(DataIntegrityViolationException e){throw new BusinessException("Conflit concurrent de délivrance ou d'idempotence.",e);}
 }
 @Transactional(readOnly=true) public Delivrance consulter(Long id){return delivrances.findWithLignesById(id).orElseThrow(()->new ResourceNotFoundException("Délivrance introuvable : "+id));}
 @Transactional(readOnly=true) public Delivrance rechercherParOrdonnance(String reference){return delivrances.findByReferenceOrdonnance(reference).orElseThrow(()->new ResourceNotFoundException("Délivrance introuvable pour ordonnance : "+reference));}
 @Transactional(readOnly=true) public Page<Delivrance> lister(Pageable pageable){return delivrances.findAllByOrderByDateDelivranceDescIdDesc(pageable);}
 @Transactional(readOnly=true) public long calculerStockDisponible(Long medicamentId){return Optional.ofNullable(lots.calculerStockDisponible(medicamentId,LocalDate.now(clock))).orElse(0L);}
 private static void texte(String s,String message){if(s==null||s.isBlank())throw new BusinessException(message);}
}
