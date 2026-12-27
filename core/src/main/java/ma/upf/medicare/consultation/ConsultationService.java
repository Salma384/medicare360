package ma.upf.medicare.consultation;

import jakarta.annotation.Resource;
import jakarta.annotation.security.RolesAllowed;
import jakarta.ejb.EJB;
import jakarta.ejb.SessionContext;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.validation.Validator;
import ma.upf.medicare.audit.Audite;
import ma.upf.medicare.dossier.DossierService;
import ma.upf.medicare.patient.Patient;
import ma.upf.medicare.security.ControleAcces;

@Stateless
@RolesAllowed("MEDECIN")
public class ConsultationService {
    @PersistenceContext
    EntityManager em;
    @Resource
    SessionContext ctx;
    @Resource
    Validator validator;
    @EJB
    ControleAcces acces;
    @EJB
    ReferentielCache referentiel;
    @EJB
    DossierService dossiers;

    @Audite(action = "CREATION", entite = "Consultation")
    public Long creer(ConsultationDTO dto) {
        var erreurs = validator.validate(dto);
        if (!erreurs.isEmpty()) {
            throw new ConsultationException("Compte rendu incomplet");
        }
        acces.verifier(dto.patientId());
        if (!referentiel.codeConnu(dto.codeCim10())) {
            throw new ConsultationException("Code CIM-10 inconnu : " + dto.codeCim10());
        }
        Patient patient = em.find(Patient.class, dto.patientId());
        if (patient == null) {
            throw new ConsultationException("Patient introuvable");
        }
        Consultation c = new Consultation();
        c.patient = patient;
        c.loginMedecin = ctx.getCallerPrincipal().getName();
        c.motif = dto.motif();
        c.examen = dto.examen();
        c.codeCim10 = dto.codeCim10();
        c.constantes = new Constantes();
        c.constantes.temperature = dto.temperature();
        c.constantes.tensionSystolique = dto.tensionSystolique();
        c.constantes.tensionDiastolique = dto.tensionDiastolique();
        c.constantes.pouls = dto.pouls();
        c.constantes.poids = dto.poids();
        em.persist(c);
        dossiers.ajouterPathologie(dto.patientId(), c.codeCim10);
        return c.id;
    }
}
