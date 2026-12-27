package ma.upf.medicare.agenda;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import jakarta.ejb.SessionContext;
import jakarta.enterprise.event.Event;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.TypedQuery;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Stream;
import ma.upf.medicare.patient.Patient;
import ma.upf.medicare.personnel.Medecin;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ListeAttenteTest {
    private final EntityManager em = mock(EntityManager.class);
    private final Patient patient = mock(Patient.class);
    private final ListeAttenteService service = new ListeAttenteService();
    private Event<EvenementRdv> evenements;
    private TypedQuery<AttenteRendezVous> attentes;
    private TypedQuery<RendezVous> rendezVous;
    private TypedQuery<Long> compteurs;
    private TypedQuery<LocalDateTime> absences;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void preparer() {
        evenements = mock(Event.class);
        attentes = requete(AttenteRendezVous.class);
        rendezVous = requete(RendezVous.class);
        compteurs = requete(Long.class);
        absences = requete(LocalDateTime.class);
        when(compteurs.getSingleResult()).thenReturn(0L);
        when(rendezVous.getResultStream()).thenAnswer(i -> Stream.empty());
        service.em = em;
        service.evenements = evenements;
        service.ctx = mock(SessionContext.class);
    }

    @SuppressWarnings("unchecked")
    private <T> TypedQuery<T> requete(Class<T> type) {
        TypedQuery<T> q = mock(TypedQuery.class, RETURNS_SELF);
        when(em.createQuery(anyString(), eq(type))).thenReturn(q);
        return q;
    }

    private Creneau creneau(LocalDateTime debut) {
        Creneau c = new Creneau();
        c.medecin = new Medecin();
        c.debut = debut;
        c.duree = 30;
        c.reserve = true;
        return c;
    }

    private RendezVous rdv(LocalDateTime debut) {
        RendezVous r = new RendezVous();
        r.patient = patient;
        r.creneau = creneau(debut);
        return r;
    }

    private AttenteRendezVous attente() {
        AttenteRendezVous a = new AttenteRendezVous();
        a.patient = patient;
        a.avantInsertion();
        return a;
    }

    @Test
    void inscritUnPatientExistant() {
        assertThrows(AgendaException.class, () -> service.inscrire(1L, 2L));

        when(em.find(Medecin.class, 1L)).thenReturn(new Medecin());
        when(em.find(Patient.class, 2L)).thenReturn(patient);
        service.inscrire(1L, 2L);

        verify(em).persist(any(AttenteRendezVous.class));
    }

    @Test
    void accepteUneProposition() {
        assertThrows(AgendaException.class, () -> service.accepter(3L));
        AttenteRendezVous a = attente();
        a.creneauPropose = creneau(LocalDateTime.now().plusDays(1));
        a.expireLe = LocalDateTime.now().plusHours(1);
        when(em.find(AttenteRendezVous.class, 3L, LockModeType.PESSIMISTIC_WRITE)).thenReturn(a);

        service.accepter(3L);

        verify(em).persist(any(RendezVous.class));
        verify(em).remove(a);
    }

    @Test
    void confirmeEtAnnuleEnProposantLeCreneau() {
        RendezVous r = rdv(LocalDateTime.now().plusHours(5));
        when(em.find(RendezVous.class, 4L, LockModeType.PESSIMISTIC_WRITE)).thenReturn(r);
        AttenteRendezVous premier = attente();
        when(attentes.getResultList()).thenReturn(List.of(premier));

        service.confirmerPresence(4L);
        service.annuler(4L);

        assertTrue(r.confirme);
        assertEquals(StatutRendezVous.ANNULE, r.statut);
        assertSame(r.creneau, premier.creneauPropose);
        verify(evenements).fire(any(EvenementRdv.class));
        assertThrows(AgendaException.class, () -> service.annuler(4L));
    }

    @Test
    void refuseUneAnnulationTardive() {
        RendezVous r = rdv(LocalDateTime.now().plusHours(1));
        when(em.find(RendezVous.class, 4L, LockModeType.PESSIMISTIC_WRITE)).thenReturn(r);

        assertThrows(AgendaException.class, () -> service.annuler(4L));
    }

    @Test
    void lesTachesExpirentLiberentEtRappellent() {
        TachesRendezVous taches = new TachesRendezVous();
        taches.em = em;
        taches.evenements = evenements;
        AttenteRendezVous expiree = attente();
        expiree.creneauPropose = creneau(LocalDateTime.now().plusDays(3));
        RendezVous nonConfirme = rdv(LocalDateTime.now().plusHours(20));
        RendezVous aRappeler = rdv(LocalDateTime.now().plusHours(40));
        when(attentes.getResultList()).thenReturn(List.of(expiree), List.of());
        when(rendezVous.getResultList()).thenReturn(List.of(nonConfirme), List.of(aRappeler));

        taches.rappels = mock(RappelService.class);

        taches.executer();

        verify(taches.rappels).envoyerRappels(any(LocalDateTime.class));
        RappelService rappels = new RappelService();
        rappels.em = em;
        rappels.evenements = evenements;
        rappels.envoyerRappels(LocalDateTime.now());

        verify(em).remove(expiree);
        assertFalse(expiree.creneauPropose.reserve);
        assertEquals(StatutRendezVous.ANNULE, nonConfirme.statut);
        assertTrue(aRappeler.rappelEnvoye);
        verify(evenements, times(2)).fire(any(EvenementRdv.class));
    }

    @Test
    void reserveEtVerifieLeBlocageEnLigne() {
        ReservationService reservation = new ReservationService();
        reservation.em = em;
        reservation.ctx = mock(SessionContext.class);
        reservation.creneauId = 1L;
        Creneau c = creneau(LocalDateTime.now().plusHours(3));
        c.reserve = false;
        when(em.find(Creneau.class, 1L, LockModeType.PESSIMISTIC_WRITE)).thenReturn(c);
        when(em.find(Patient.class, 2L, LockModeType.PESSIMISTIC_WRITE)).thenReturn(patient);

        reservation.confirmer(2L);

        assertTrue(c.reserve);
        LocalDateTime hier = LocalDateTime.now().minusDays(1);
        when(absences.getResultList()).thenReturn(List.of(hier, hier, hier));
        assertThrows(AgendaException.class,
                () -> ReglesReservation.verifier(em, c, patient, true));
    }

    @Test
    void refuseUnChevauchement() {
        Creneau c = creneau(LocalDateTime.now().plusDays(2));
        RendezVous existant = rdv(c.debut);
        when(rendezVous.getResultStream()).thenAnswer(i -> Stream.of(existant));

        assertThrows(AgendaException.class,
                () -> ReglesReservation.verifier(em, c, patient, false));
    }
}
