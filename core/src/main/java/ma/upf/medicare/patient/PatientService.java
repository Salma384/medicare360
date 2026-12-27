package ma.upf.medicare.patient;

import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.validation.Valid;
import ma.upf.medicare.agenda.Choix;
import ma.upf.medicare.audit.Audite;
import jakarta.annotation.security.RolesAllowed;
import jakarta.annotation.Resource;
import jakarta.ejb.SessionContext;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import ma.upf.medicare.dossier.DossierMedical;
import ma.upf.medicare.personnel.Medecin;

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

    @Resource
    SessionContext ctx;

    @RolesAllowed("ADMIN")
    @Audite(action = "AFFECTATION_MEDECIN", entite = "Patient")
    public void affecterMedecin(Long patientId, Long medecinId) {
        Medecin m = em.find(Medecin.class, medecinId);
        if (m == null) {
            throw new PatientException("Médecin introuvable");
        }
        trouver(patientId).medecinTraitant = m;
    }

    @RolesAllowed({"ADMIN", "MEDECIN", "INFIRMIER"})
    @Audite(action = "RECHERCHE", entite = "Patient")
    public List<PatientDTO> rechercher(RechercheDTO r, int page, int taille) {
        boolean parPathologie = r.pathologie() != null && !r.pathologie().isBlank();
        if (parPathologie && !ctx.isCallerInRole("MEDECIN") && !ctx.isCallerInRole("INFIRMIER")) {
            throw new PatientException("Recherche par pathologie non autorisée");
        }
        var cb = em.getCriteriaBuilder();
        var requete = cb.createQuery(Patient.class);
        var p = requete.from(Patient.class);
        List<Predicate> filtres = new ArrayList<>();
        filtres.add(cb.isFalse(p.get("archive")));
        if (r.nom() != null && !r.nom().isBlank()) {
            filtres.add(cb.like(cb.lower(p.get("nom")), "%" + r.nom().toLowerCase() + "%"));
        }
        if (r.cin() != null && !r.cin().isBlank()) {
            filtres.add(cb.equal(p.get("cin"), r.cin()));
        }
        if (r.dateNaissance() != null) {
            filtres.add(cb.equal(p.get("dateNaissance"), r.dateNaissance()));
        }
        if (r.medecinId() != null) {
            filtres.add(cb.equal(p.get("medecinTraitant").get("id"), r.medecinId()));
        }
        if (parPathologie) {
            var sous = requete.subquery(Long.class);
            var d = sous.from(DossierMedical.class);
            var a = d.join("antecedents");
            sous.select(d.get("patient").get("id"))
                .where(cb.like(cb.lower(a.get("libelle")),
                        "%" + r.pathologie().toLowerCase() + "%"));
            var codee = requete.subquery(Long.class);
            var d2 = codee.from(DossierMedical.class);
            var diagnostic = d2.join("pathologies");
            codee.select(d2.get("patient").get("id"))
                .where(cb.like(cb.lower(diagnostic.get("libelle")),
                        "%" + r.pathologie().toLowerCase() + "%"));
            filtres.add(cb.or(p.get("id").in(sous), p.get("id").in(codee)));
        }
        requete.where(filtres.toArray(new Predicate[0]))
               .orderBy(cb.asc(p.get("nom")), cb.asc(p.get("id")));
        int limite = Math.min(Math.max(taille, 1), 100);
        return em.createQuery(requete)
                .setFirstResult(Math.max(page, 0) * limite)
                .setMaxResults(limite)
                .getResultList().stream().map(this::versDto).toList();
    }

    @RolesAllowed({"ADMIN", "MEDECIN", "INFIRMIER"})
    public List<Choix> medecins() {
        return em.createQuery("SELECT m FROM Medecin m ORDER BY m.id", Medecin.class)
                .getResultList().stream()
                .map(m -> new Choix(m.getId(), m.getNomComplet()))
                .toList();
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