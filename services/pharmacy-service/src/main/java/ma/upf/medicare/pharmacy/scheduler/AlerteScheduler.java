package ma.upf.medicare.pharmacy.scheduler;

import ma.upf.medicare.pharmacy.repository.MedicamentRepository;
import ma.upf.medicare.pharmacy.service.AlerteService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import java.util.List;

@Component
@ConditionalOnProperty(prefix="pharmacy.alertes.scheduler",name="enabled",havingValue="true",matchIfMissing=true)
public class AlerteScheduler {
 private static final Logger log=LoggerFactory.getLogger(AlerteScheduler.class);
 private final AlerteService alertes; private final MedicamentRepository medicaments; private final int batchSize;
 public AlerteScheduler(AlerteService alertes,MedicamentRepository medicaments,@Value("${pharmacy.alertes.scheduler.batch-size:100}") int batchSize){if(batchSize<1)throw new IllegalArgumentException("scheduler batch-size doit être positif");this.alertes=alertes;this.medicaments=medicaments;this.batchSize=batchSize;}
 @Scheduled(fixedDelayString="${pharmacy.alertes.scheduler.fixed-delay:300000}",initialDelayString="${pharmacy.alertes.scheduler.initial-delay:30000}")
 public void detecterPeremptions(){Long cursor=null;while(true){List<Long> ids=medicaments.findIdsAfter(cursor,PageRequest.of(0,batchSize));if(ids.isEmpty())return;for(Long id:ids){try{alertes.traiterMedicamentPourScheduler(id);}catch(RuntimeException e){log.error("Échec du traitement des alertes pour medicamentId={}",id,e);}}cursor=ids.get(ids.size()-1);if(ids.size()<batchSize)return;}}
}
