package ma.upf.medicare.patient;

import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.validation.Valid;
import ma.upf.medicare.audit.Audite;
import jakarta.annotation.security.RolesAllowed;

@Stateless
public class PatientService {
    @PersistenceContext
    EntityManager em;

@Audite(action = "CREATION", entite = "Patient")
@RolesAllowed({"ADMIN", "MEDECIN"})

    public PatientDTO creer(@Valid PatientDTO dto) {
        verifierCin(dto.cin());
        Patient p = new Patient();
        appliquer(dto, p);
        em.persist(p);
        return versDto(p);
    }

@Audite(action = "MODIFICATION", entite = "Patient")
@RolesAllowed({"ADMIN", "MEDECIN"})

    public PatientDTO modifier(Long id, @Valid PatientDTO dto) {
        Patient p = trouver(id);
        if (p.version != dto.version()) {
            throw new PatientException("Dossier modifié entre-temps, rechargez la page");
        }
        if (!p.cin.equals(dto.cin())) {
            verifierCin(dto.cin());
        }
        appliquer(dto, p);
        em.flush();
        return versDto(p);
    }

@Audite(action = "ARCHIVAGE", entite = "Patient")
@RolesAllowed({"ADMIN", "MEDECIN"})

    public void archiver(Long id) {
        trouver(id).archive = true;
    }

@Audite(action = "LECTURE", entite = "Patient")
@RolesAllowed({"ADMIN", "MEDECIN", "INFIRMIER"})

    public PatientDTO consulter(Long id) {
        return versDto(trouver(id));
    }

    private Patient trouver(Long id) {
        Patient p = em.find(Patient.class, id);
        if (p == null) {
            throw new PatientException("Patient introuvable");
        }
        return p;
    }

    private void verifierCin(String cin) {
        long total = em.createNamedQuery("Patient.compterParCin", Long.class)
                .setParameter("cin", cin)
                .getSingleResult();
        if (total > 0) {
            throw new PatientException("Ce CIN existe déjà");
        }
    }

    private void appliquer(PatientDTO d, Patient p) {
        p.cin = d.cin();
        p.nom = d.nom();
        p.prenom = d.prenom();
        p.dateNaissance = d.dateNaissance();
        if (p.contact == null) {
            p.contact = new Contact();
        }
        p.contact.telephone = d.telephone();
        p.contact.email = d.email();
        p.contact.adresse = d.adresse();
        p.mutuelle = d.mutuelle();
        p.numeroAdherent = d.numeroAdherent();
    }

    private PatientDTO versDto(Patient p) {
        Contact c = p.contact == null ? new Contact() : p.contact;
        return new PatientDTO(p.id, p.version, p.cin, p.nom, p.prenom, p.dateNaissance,
                c.telephone, c.email, c.adresse, p.mutuelle, p.numeroAdherent, p.archive);
    }
}