package ma.upf.medicare.web;

import jakarta.ejb.EJB;
import jakarta.ejb.EJBException;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.HttpConstraint;
import jakarta.servlet.annotation.ServletSecurity;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.logging.Level;
import java.util.logging.Logger;
import ma.upf.medicare.agenda.AgendaException;
import ma.upf.medicare.agenda.AgendaService;
import ma.upf.medicare.agenda.Choix;
import ma.upf.medicare.agenda.ListeAttenteService;
import ma.upf.medicare.agenda.PortailRendezVous;
import ma.upf.medicare.agenda.ReservationService;
import ma.upf.medicare.security.AccesRefuseException;
import ma.upf.medicare.web.model.NavigationMenuBuilder;

@WebServlet("/rendezvous")
@ServletSecurity(@HttpConstraint(rolesAllowed = {"ADMIN", "MEDECIN", "INFIRMIER", "PATIENT"}))
public class RendezVousServlet extends HttpServlet {
    private static final Logger LOG = Logger.getLogger(RendezVousServlet.class.getName());
    static final String ASSISTANT = "assistantReservation";

    /** Étapes en cours, gardées dans la session HTTP avec l'EJB @Stateful. */
    static class Assistant implements Serializable {
        private static final long serialVersionUID = 1L;
        transient ReservationService reservation;
        transient List<Choix> medecins = List.of();
        transient List<Choix> creneaux;
        Long medecinId;
    }

    @Inject
    transient Instance<ReservationService> reservations;
    @EJB
    transient AgendaService agenda;
    @EJB
    transient ListeAttenteService attente;
    @EJB
    transient PortailRendezVous portail;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) {
        afficher(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) {
        try {
            traiter(req);
        } catch (AccesRefuseException e) {
            erreur(resp, HttpServletResponse.SC_FORBIDDEN);
            return;
        } catch (AgendaException e) {
            req.setAttribute("erreur", e.getMessage());
        } catch (NumberFormatException | DateTimeParseException e) {
            req.setAttribute("saisieInvalide", true);
        } catch (EJBException e) {
            LOG.log(Level.WARNING, "Réservation interrompue", e);
            req.getSession().removeAttribute(ASSISTANT);
            req.setAttribute("sessionExpiree", true);
        }
        afficher(req, resp);
    }

    private void traiter(HttpServletRequest req) {
        String action = String.valueOf(req.getParameter("action"));
        Assistant a = (Assistant) req.getSession().getAttribute(ASSISTANT);
        if (action.equals("specialite")) {
            a = new Assistant();
            a.reservation = reservations.get();
            a.medecins = a.reservation.choisirSpecialite(req.getParameter("specialite")).stream()
                    .map(m -> new Choix(m.id(), m.nom() + " " + m.prenom())).toList();
            req.getSession().setAttribute(ASSISTANT, a);
            return;
        }
        if (action.equals("medecin") || action.equals("confirmer")) {
            if (a == null || a.reservation == null) {
                req.setAttribute("sessionExpiree", true);
                return;
            }
            if (action.equals("medecin")) {
                choisirJour(req, a);
            } else {
                a.reservation.choisirCreneau(nombre(req, "creneau"));
                a.reservation.confirmer(patient(req));
                req.getSession().removeAttribute(ASSISTANT);
                req.setAttribute("ok", true);
            }
            return;
        }
        switch (action) {
            case "attente" -> attente.inscrire(nombre(req, "medecin"), patient(req));
            case "presence" -> attente.confirmerPresence(nombre(req, "id"));
            case "annuler" -> attente.annuler(nombre(req, "id"));
            case "accepter" -> attente.accepter(nombre(req, "id"));
            case "generer" -> agenda.generer(portail.medecinConnecte(),
                    LocalDate.parse(req.getParameter("jour")),
                    LocalTime.of(9, 0), LocalTime.of(12, 0), 30);
            case "honore" -> attente.cloturer(nombre(req, "id"), true);
            case "absent" -> attente.cloturer(nombre(req, "id"), false);
            case "conge" -> agenda.ajouterConge(portail.medecinConnecte(),
                    LocalDate.parse(req.getParameter("debut")),
                    LocalDate.parse(req.getParameter("fin")));
            case "ferie" -> agenda.ajouterJourFerie(LocalDate.parse(req.getParameter("jour")),
                    req.getParameter("libelle"));
            default -> throw new AgendaException("Action inconnue");
        }
        req.setAttribute("ok", true);
    }

    private void choisirJour(HttpServletRequest req, Assistant a) {
        a.medecinId = nombre(req, "medecin");
        a.reservation.choisirMedecin(a.medecinId);
        DateTimeFormatter heure = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
        a.creneaux = agenda.libres(a.medecinId, LocalDate.parse(req.getParameter("jour"))).stream()
                .filter(c -> c.debut().isAfter(LocalDateTime.now()))
                .map(c -> new Choix(c.id(), heure.format(c.debut()))).toList();
    }

    private static Long nombre(HttpServletRequest req, String nom) {
        return Long.valueOf(req.getParameter(nom));
    }

    /** Vide pour un patient : le service utilise alors sa propre fiche. */
    private static Long patient(HttpServletRequest req) {
        String valeur = req.getParameter("patient");
        if (valeur != null && !valeur.isBlank()) {
            return Long.valueOf(valeur.trim());
        }
        if (req.isUserInRole("PATIENT")) {
            return null;
        }
        throw new NumberFormatException("patient");
    }

    private void afficher(HttpServletRequest req, HttpServletResponse resp) {
        try {
            var roles = NavigationMenuBuilder.resolveUserRoles(req);
            req.setAttribute("principalName", req.getUserPrincipal().getName());
            req.setAttribute("primaryRole", roles.getFirst());
            req.setAttribute("menuItems", NavigationMenuBuilder.buildMenu(roles));
            var locale = req.getSession().getAttribute("medicareLocale");
            req.setAttribute("currentLocale", locale instanceof Locale l ? l.getLanguage() : "fr");
            Assistant a = (Assistant) req.getSession().getAttribute(ASSISTANT);
            if (a != null) {
                req.setAttribute("medecins", a.medecins);
                req.setAttribute("creneaux", a.creneaux);
                req.setAttribute("medecinChoisi", a.medecinId);
            }
            req.setAttribute("specialites", portail.specialites());
            charger(req);
            req.getRequestDispatcher("/WEB-INF/views/rendezvous.jsp").forward(req, resp);
        } catch (ServletException | IOException e) {
            LOG.log(Level.SEVERE, "Affichage des rendez-vous impossible", e);
            erreur(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        }
    }

    private void charger(HttpServletRequest req) {
        try {
            String valeur = req.getParameter("patient");
            boolean choisi = valeur != null && !valeur.isBlank();
            if (choisi || req.isUserInRole("PATIENT")) {
                Long id = choisi ? Long.valueOf(valeur.trim()) : null;
                req.setAttribute("rendezVous", portail.rendezVous(id));
                req.setAttribute("propositions", portail.propositions(id));
                if (!req.isUserInRole("PATIENT")) {
                    req.setAttribute("aCloturer", portail.aCloturer(id));
                }
            }
        } catch (AgendaException e) {
            req.setAttribute("erreur", e.getMessage());
        } catch (NumberFormatException e) {
            req.setAttribute("saisieInvalide", true);
        }
    }

    private void erreur(HttpServletResponse resp, int code) {
        try {
            resp.sendError(code);
        } catch (IOException e) {
            LOG.log(Level.SEVERE, "Envoi de l'erreur impossible", e);
        }
    }
}
