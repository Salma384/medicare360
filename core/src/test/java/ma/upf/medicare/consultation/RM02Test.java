package ma.upf.medicare.consultation;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import jakarta.enterprise.event.Event;
import jakarta.persistence.EntityManager;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import java.util.List;
import java.util.Set;
import ma.upf.medicare.patient.Patient;
import ma.upf.medicare.security.ControleAcces;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RM02Test {
    private final IncompatibilitesValidator regle = new IncompatibilitesValidator();
    private final OrdonnanceService service = new OrdonnanceService();
    private final LigneDTO warfarine = new LigneDTO("Warfarine", "1 par jour", 5);
    private final LigneDTO aspirine = new LigneDTO("Aspirine", "1 par jour", 5);

    @BeforeEach
    @SuppressWarnings("unchecked")
    void preparer() {
        service.em = mock(EntityManager.class);
        service.validator = mock(Validator.class);
        service.acces = mock(ControleAcces.class);
        service.alertes = mock(Event.class);
    }

    private DemandeOrdonnance demande(String justification) {
        return new DemandeOrdonnance(1L, List.of(warfarine, aspirine), justification);
    }

    private Consultation consultation() {
        Consultation c = new Consultation();
        c.patient = mock(Patient.class);
        return c;
    }

    @Test
    void bloqueSansJustification() {
        assertFalse(regle.isValid(demande(null), null));
        assertFalse(regle.isValid(demande("  "), null));
        assertTrue(regle.isValid(demande("Surveillance prévue"), null));
        assertTrue(regle.isValid(new DemandeOrdonnance(1L, List.of(aspirine), null), null));
        assertTrue(regle.isValid(null, null));
    }

    @Test
    @SuppressWarnings("unchecked")
    void refuseUneDemandeInvalide() {
        ConstraintViolation<DemandeOrdonnance> erreur = mock(ConstraintViolation.class);
        when(erreur.getMessage()).thenReturn("Justification obligatoire");
        DemandeOrdonnance d = demande(null);
        when(service.validator.validate(d)).thenReturn(Set.of(erreur));

        var e = assertThrows(ConsultationException.class, () -> service.prescrire(d));

        assertTrue(e.getMessage().contains("warfarine + aspirine"));
        verify(service.em, never()).persist(any());
    }

    @Test
    void forceAvecJustificationEtAlerte() {
        assertThrows(ConsultationException.class, () -> service.prescrire(demande("Motif")));
        when(service.em.find(Consultation.class, 1L)).thenReturn(consultation());

        service.prescrire(demande("Motif"));

        verify(service.em).persist(any(Ordonnance.class));
        verify(service.alertes).fire(any(AlertePharmacien.class));
        assertDoesNotThrow(() -> new JournalAlertes()
                .recevoir(new AlertePharmacien(1L, List.of("a + b"), "Motif")));
    }
}
