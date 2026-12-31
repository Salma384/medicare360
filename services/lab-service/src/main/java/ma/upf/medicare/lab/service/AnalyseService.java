package ma.upf.medicare.lab.service;

import ma.upf.medicare.lab.dto.DemandeAnalyseResponse;
import ma.upf.medicare.lab.dto.ResultatAnalyseResponse;
import ma.upf.medicare.lab.entity.DemandeAnalyse;
import ma.upf.medicare.lab.entity.OutboxEvent;
import ma.upf.medicare.lab.entity.ResultatAnalyse;
import ma.upf.medicare.lab.enums.NiveauResultat;
import ma.upf.medicare.lab.enums.StatutAnalyse;
import ma.upf.medicare.lab.repository.DemandeAnalyseRepository;
import ma.upf.medicare.lab.repository.OutboxEventRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Service
public class AnalyseService {

    private final DemandeAnalyseRepository demandes;
    private final OutboxEventRepository outbox;

    public AnalyseService(DemandeAnalyseRepository demandes, OutboxEventRepository outbox) {
        this.demandes = demandes;
        this.outbox = outbox;
    }

    @Transactional
    public DemandeAnalyse recevoirDemande(String refDemande, String refPatient, String refMedecin, String refConsultation) {
        return demandes.findByReferenceDemande(refDemande)
            .orElseGet(() -> demandes.save(new DemandeAnalyse(refDemande, refPatient, refMedecin, refConsultation)));
    }

    @Transactional
    public DemandeAnalyse prelever(Long id) {
        DemandeAnalyse d = consulter(id);
        if (d.getStatut() != StatutAnalyse.DEMANDEE) {
            throw new IllegalStateException("Transition invalide vers PRELEVEE depuis " + d.getStatut());
        }
        d.setStatut(StatutAnalyse.PRELEVEE);
        return demandes.save(d);
    }

    @Transactional
    public DemandeAnalyse demarrerAnalyse(Long id) {
        DemandeAnalyse d = consulter(id);
        if (d.getStatut() != StatutAnalyse.PRELEVEE) {
            throw new IllegalStateException("Transition invalide vers EN_ANALYSE depuis " + d.getStatut());
        }
        d.setStatut(StatutAnalyse.EN_ANALYSE);
        return demandes.save(d);
    }

    @Transactional
    public ResultatAnalyse saisirResultat(Long id, String codeParametre, BigDecimal valeur, String unite,
                                          BigDecimal normalMin, BigDecimal normalMax,
                                          BigDecimal critiqueMin, BigDecimal critiqueMax, String commentaire) {
        DemandeAnalyse d = consulter(id);
        if (d.getStatut() != StatutAnalyse.EN_ANALYSE) {
            throw new IllegalStateException("Saisie impossible hors statut EN_ANALYSE");
        }
        NiveauResultat niveau = evaluerNiveau(valeur, normalMin, normalMax, critiqueMin, critiqueMax);
        ResultatAnalyse res = new ResultatAnalyse(d, codeParametre, valeur, unite, normalMin, normalMax, critiqueMin, critiqueMax, niveau, commentaire);
        d.getResultats().add(res);
        demandes.save(d);

        if (niveau == NiveauResultat.CRITIQUE_BAS || niveau == NiveauResultat.CRITIQUE_HAUT) {
            String payload = "{\"eventType\":\"ResultatCritiqueDetecte\",\"referenceDemande\":\"" + d.getReferenceDemande()
                + "\",\"referenceMedecin\":\"" + d.getReferenceMedecin() + "\",\"codeParametre\":\"" + codeParametre
                + "\",\"valeur\":" + valeur + ",\"niveau\":\"" + niveau + "\"}";
            outbox.save(new OutboxEvent(UUID.randomUUID().toString(), "ResultatCritiqueDetecte", "medicare.events", payload, d.getReferenceDemande()));
        }
        return res;
    }

    @Transactional
    public DemandeAnalyse valider(Long id) {
        DemandeAnalyse d = consulter(id);
        if (d.getStatut() != StatutAnalyse.EN_ANALYSE || d.getResultats().isEmpty()) {
            throw new IllegalStateException("Validation impossible sans résultats ou hors EN_ANALYSE");
        }
        d.setStatut(StatutAnalyse.VALIDEE);
        demandes.save(d);
        String payload = "{\"eventType\":\"ResultatAnalyseValide\",\"referenceDemande\":\"" + d.getReferenceDemande() + "\"}";
        outbox.save(new OutboxEvent(UUID.randomUUID().toString(), "ResultatAnalyseValide", "medicare.events", payload, d.getReferenceDemande()));
        return d;
    }

    @Transactional
    public DemandeAnalyse marquerTransmise(Long id) {
        DemandeAnalyse d = consulter(id);
        if (d.getStatut() != StatutAnalyse.VALIDEE) {
            throw new IllegalStateException("Transmission impossible hors VALIDEE");
        }
        d.setStatut(StatutAnalyse.TRANSMISE);
        return demandes.save(d);
    }

    @Transactional(readOnly = true)
    public DemandeAnalyse consulter(Long id) {
        return demandes.findById(id).orElseThrow(() -> new IllegalArgumentException("Demande introuvable : " + id));
    }

    @Transactional(readOnly = true)
    public Page<DemandeAnalyse> lister(Pageable pageable) {
        return demandes.findAll(pageable);
    }

    @Transactional(readOnly = true)
    public Page<DemandeAnalyseResponse> listerDtos(Pageable pageable) {
        return demandes.findAll(pageable).map(DemandeAnalyseResponse::from);
    }

    @Transactional(readOnly = true)
    public DemandeAnalyseResponse consulterDto(Long id) {
        return DemandeAnalyseResponse.from(consulter(id));
    }

    @Transactional(readOnly = true)
    public Page<DemandeAnalyseResponse> listerParPatientDtos(String referencePatient, Pageable pageable) {
        return demandes.findByReferencePatient(referencePatient, pageable).map(DemandeAnalyseResponse::from);
    }

    @Transactional(readOnly = true)
    public java.util.List<ResultatAnalyseResponse> listerResultatsDtos(Long id) {
        return consulter(id).getResultats().stream().map(ResultatAnalyseResponse::from).toList();
    }

    @Transactional
    public DemandeAnalyseResponse preleverDto(Long id) {
        return DemandeAnalyseResponse.from(prelever(id));
    }

    @Transactional
    public DemandeAnalyseResponse demarrerAnalyseDto(Long id) {
        return DemandeAnalyseResponse.from(demarrerAnalyse(id));
    }

    @Transactional
    public ResultatAnalyseResponse saisirResultatDto(
            Long id, String codeParametre, BigDecimal valeur, String unite,
            BigDecimal normalMin, BigDecimal normalMax,
            BigDecimal critiqueMin, BigDecimal critiqueMax, String commentaire) {
        return ResultatAnalyseResponse.from(saisirResultat(
            id, codeParametre, valeur, unite, normalMin, normalMax, critiqueMin, critiqueMax, commentaire));
    }

    @Transactional
    public DemandeAnalyseResponse validerDto(Long id) {
        return DemandeAnalyseResponse.from(valider(id));
    }

    @Transactional
    public DemandeAnalyseResponse marquerTransmiseDto(Long id) {
        return DemandeAnalyseResponse.from(marquerTransmise(id));
    }

    private static NiveauResultat evaluerNiveau(BigDecimal v, BigDecimal nMin, BigDecimal nMax, BigDecimal cMin, BigDecimal cMax) {
        if (cMin != null && v.compareTo(cMin) < 0) return NiveauResultat.CRITIQUE_BAS;
        if (cMax != null && v.compareTo(cMax) > 0) return NiveauResultat.CRITIQUE_HAUT;
        if ((nMin != null && v.compareTo(nMin) < 0) || (nMax != null && v.compareTo(nMax) > 0)) {
            return NiveauResultat.ANORMAL_NON_CRITIQUE;
        }
        return NiveauResultat.NORMAL;
    }
}
