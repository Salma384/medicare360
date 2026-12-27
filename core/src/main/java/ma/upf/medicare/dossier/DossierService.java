package ma.upf.medicare.dossier;

import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import ma.upf.medicare.audit.Audite;
import ma.upf.medicare.patient.Patient;
import ma.upf.medicare.patient.PatientException;
import jakarta.annotation.security.RolesAllowed;

@Stateless
public class DossierService {
    @jakarta.ejb.EJB
    ma.upf.medicare.security.ControleAcces acces;

    @PersistenceContext
    EntityManager em;

    @Audite(action = "LECTURE", entite = "DossierMedical")
@RolesAllowed({"MEDECIN", "INFIRMIER"})

    public DossierDTO consulter(Long patientId) {
        return versDto(patientId, trouver(patientId));
    }

    @Audite(action = "MODIFICATION", entite = "DossierMedical")
@RolesAllowed("MEDECIN")

    public void definirGroupeSanguin(Long patientId, String groupe) {
        trouver(patientId).groupeSanguin = groupe;
    }

    @Audite(action = "MODIFICATION", entite = "DossierMedical")
@RolesAllowed("MEDECIN")

    public void ajouterAntecedent(Long patientId, String libelle) {
        Antecedent a = new Antecedent();
        a.libelle = libelle;
        trouver(patientId).antecedents.add(a);
    }

    @Audite(action = "MODIFICATION", entite = "DossierMedical")
@RolesAllowed("MEDECIN")

    public void ajouterAllergie(Long patientId, String libelle) {
        Allergie a = new Allergie();
        a.libelle = libelle;
        trouver(patientId).allergies.add(a);
    }

    @Audite(action = "MODIFICATION", entite = "DossierMedical")
@RolesAllowed("MEDECIN")

    public void ajouterTraitement(Long patientId, String libelle) {
        Traitement t = new Traitement();
        t.libelle = libelle;
        trouver(patientId).traitements.add(t);
    }

    @Audite(action = "MODIFICATION", entite = "DossierMedical")
    @RolesAllowed("MEDECIN")
    public void ajouterPathologie(Long patientId, String code) {
        trouver(patientId).pathologies.add(em.find(Pathologie.class, code));
    }

    private DossierMedical trouver(Long patientId) {
        acces.verifier(patientId);
        var resultats = em.createQuery(
                "SELECT d FROM DossierMedical d WHERE d.patient.id = :id", DossierMedical.class)
                .setParameter("id", patientId)
                .getResultList();
        if (!resultats.isEmpty()) {
            return resultats.get(0);
        }
        Patient p = em.find(Patient.class, patientId);
        if (p == null) {
            throw new PatientException("Patient introuvable");
        }
        DossierMedical d = new DossierMedical();
        d.patient = p;
        em.persist(d);
        return d;
    }

    private DossierDTO versDto(Long patientId, DossierMedical d) {
        return new DossierDTO(patientId, d.groupeSanguin,
                d.antecedents.stream().map(a -> a.libelle).toList(),
                d.allergies.stream().map(a -> a.libelle).toList(),
                d.traitements.stream().map(t -> t.libelle).toList(),
                d.pathologies.stream().map(Pathologie::getLibelle).sorted().toList());
    }
}