package ma.upf.medicare.consultation;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import jakarta.enterprise.event.Event;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import ma.upf.medicare.patient.Patient;
import ma.upf.medicare.security.ControleAcces;
import org.junit.jupiter.api.Test;

class HistoriqueTest {
    private final EntityManager em = mock(EntityManager.class);
    private final ControleAcces acces = mock(ControleAcces.class);

    private Consultation consultation() {
        Consultation c = new Consultation();
        c.patient = mock(Patient.class);
        c.date = LocalDateTime.of(2026, 12, 1, 10, 0);
        c.motif = "Toux";
        c.codeCim10 = "J00";
        c.loginMedecin = "medecin1";
        return c;
    }

    private Ordonnance ordonnance() {
        Ordonnance o = new Ordonnance();
        o.consultation = consultation();
        LigneOrdonnance l = new LigneOrdonnance();
        l.medicament = "Paracétamol";
        l.posologie = "3 par jour";
        l.dureeJours = 5;
        o.lignes.add(l);
        return o;
    }

    @SuppressWarnings("unchecked")
    private <T> void resultat(Class<T> type, T valeur) {
        TypedQuery<T> q = mock(TypedQuery.class, RETURNS_SELF);
        when(q.getResultList()).thenReturn(List.of(valeur));
        when(em.createQuery(anyString(), eq(type))).thenReturn(q);
    }

    @Test
    void rassembleLesEvenementsParDate() {
        HistoriqueService service = new HistoriqueService();
        service.em = em;
        service.acces = acces;
        DemandeAnalyse d = new DemandeAnalyse();
        d.consultation = consultation();
        d.examens.add("NFS");
        Hospitalisation h = new Hospitalisation();
        h.dateEntree = LocalDate.of(2026, 12, 15);
        h.motif = "Observation";
        resultat(Consultation.class, consultation());
        resultat(Ordonnance.class, ordonnance());
        resultat(DemandeAnalyse.class, d);
        resultat(Hospitalisation.class, h);

        List<EntreeHistorique> entrees = service.consulter(1L);

        assertEquals(4, entrees.size());
        assertEquals("Hospitalisation", entrees.get(0).getType());
        assertEquals("Observation", entrees.get(0).getDescription());
        assertNull(entrees.get(0).getOrdonnanceId());
    }

    @Test
    void verifieLesDatesDHospitalisation() {
        HistoriqueService service = new HistoriqueService();
        service.em = em;
        service.acces = acces;
        LocalDate jour = LocalDate.of(2026, 12, 15);
        assertThrows(ConsultationException.class,
                () -> service.hospitaliser(1L, jour, null, "x"));
        when(em.find(Patient.class, 1L)).thenReturn(mock(Patient.class));
        assertThrows(ConsultationException.class,
                () -> service.hospitaliser(1L, jour, jour.minusDays(1), "x"));

        service.hospitaliser(1L, jour, null, "Observation");

        verify(em).persist(any(Hospitalisation.class));
    }

    @Test
    @SuppressWarnings("unchecked")
    void envoieUneDemandeDAnalyses() {
        AnalyseService service = new AnalyseService();
        service.em = em;
        service.acces = acces;
        service.evenements = mock(Event.class);
        List<String> vide = List.of();
        List<String> examens = List.of("NFS");
        assertThrows(ConsultationException.class, () -> service.demander(1L, vide));
        assertThrows(ConsultationException.class, () -> service.demander(1L, examens));
        when(em.find(Consultation.class, 1L)).thenReturn(consultation());

        service.demander(1L, examens);

        verify(em).persist(any(DemandeAnalyse.class));
        verify(service.evenements).fire(any(EvenementAnalyse.class));
    }

    @Test
    void genereUnPdf() {
        OrdonnancePdfService service = new OrdonnancePdfService();
        service.em = em;
        service.acces = acces;
        assertThrows(ConsultationException.class, () -> service.generer(1L));
        when(em.find(Ordonnance.class, 1L)).thenReturn(ordonnance());

        byte[] pdf = service.generer(1L);

        assertEquals("%PDF", new String(pdf, 0, 4, StandardCharsets.US_ASCII));
        assertTrue(OrdonnancePdfService.ecrire(Collections.nCopies(90, "ligne 测试")).length > 0);
    }
}
