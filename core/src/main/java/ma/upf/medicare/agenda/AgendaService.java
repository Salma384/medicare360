package ma.upf.medicare.agenda;

import jakarta.annotation.security.RolesAllowed;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import ma.upf.medicare.personnel.Medecin;
import jakarta.annotation.Resource;
import jakarta.ejb.SessionContext;

@Stateless
public class AgendaService {
    @PersistenceContext
    EntityManager em;

    @Resource
    SessionContext ctx;

    private void verifierProprietaire(Long medecinId) {
        if (ctx.isCallerInRole("ADMIN")) {
            return;
        }
        long total = em.createQuery("SELECT COUNT(m) FROM Medecin m "
                        + "WHERE m.id = :id AND m.login = :login", Long.class)
                .setParameter("id", medecinId)
                .setParameter("login", ctx.getCallerPrincipal().getName())
                .getSingleResult();
        if (total == 0) {
            throw new AgendaException("Vous ne pouvez modifier que votre agenda");
        }
    }

    static List<LocalTime> decouper(LocalTime debut, LocalTime fin, int duree) {
        if (duree != 15 && duree != 20 && duree != 30) {
            throw new AgendaException("Durée autorisée : 15, 20 ou 30 minutes");
        }
        List<LocalTime> heures = new ArrayList<>();
        int limite = fin.toSecondOfDay() / 60;
        for (int m = debut.toSecondOfDay() / 60; m + duree <= limite; m += duree) {
            heures.add(LocalTime.ofSecondOfDay(m * 60L));
        }
        return heures;
    }

    @RolesAllowed({"ADMIN", "MEDECIN"})
    public int generer(Long medecinId, LocalDate jour, LocalTime debut, LocalTime fin, int duree) {
	verifierProprietaire(medecinId);
        Medecin medecin = trouverMedecin(medecinId);
        if (em.find(JourFerie.class, jour) != null || enConge(medecinId, jour)) {
            return 0;
        }
        if (!duJour(medecinId, jour).isEmpty()) {
            throw new AgendaException("Des créneaux existent déjà pour ce jour");
        }
        List<LocalTime> heures = decouper(debut, fin, duree);
        for (LocalTime heure : heures) {
            Creneau c = new Creneau();
            c.medecin = medecin;
            c.debut = jour.atTime(heure);
            c.duree = duree;
            em.persist(c);
        }
        return heures.size();
    }

    @RolesAllowed({"ADMIN", "MEDECIN", "INFIRMIER", "PATIENT"})
    public List<CreneauDTO> libres(Long medecinId, LocalDate jour) {
        if (em.find(JourFerie.class, jour) != null || enConge(medecinId, jour)) {
            return List.of();
        }
        return duJour(medecinId, jour).stream()
                .filter(c -> !c.reserve)
                .map(c -> new CreneauDTO(c.id, c.debut, c.duree))
                .toList();
    }

    @RolesAllowed({"ADMIN", "MEDECIN"})
    public void ajouterConge(Long medecinId, LocalDate debut, LocalDate fin) {
	verifierProprietaire(medecinId);
        if (fin.isBefore(debut)) {
            throw new AgendaException("La fin précède le début");
        }
        Conge conge = new Conge();
        conge.medecin = trouverMedecin(medecinId);
        conge.dateDebut = debut;
        conge.dateFin = fin;
        em.persist(conge);
    }

    @RolesAllowed("ADMIN")
    public void ajouterJourFerie(LocalDate jour, String libelle) {
        JourFerie ferie = new JourFerie();
        ferie.jour = jour;
        ferie.libelle = libelle;
        em.merge(ferie);
    }

    private Medecin trouverMedecin(Long id) {
        Medecin m = em.find(Medecin.class, id);
        if (m == null) {
            throw new AgendaException("Médecin introuvable");
        }
        return m;
    }

    private boolean enConge(Long medecinId, LocalDate jour) {
        return em.createQuery("SELECT COUNT(c) FROM Conge c WHERE c.medecin.id = :id "
                        + "AND c.dateDebut <= :jour AND c.dateFin >= :jour", Long.class)
                .setParameter("id", medecinId)
                .setParameter("jour", jour)
                .getSingleResult() > 0;
    }

    private List<Creneau> duJour(Long medecinId, LocalDate jour) {
        return em.createQuery("SELECT c FROM Creneau c WHERE c.medecin.id = :id "
                        + "AND c.debut >= :debut AND c.debut < :fin ORDER BY c.debut", Creneau.class)
                .setParameter("id", medecinId)
                .setParameter("debut", jour.atStartOfDay())
                .setParameter("fin", jour.plusDays(1).atStartOfDay())
                .getResultList();
    }
}