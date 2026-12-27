package ma.upf.medicare.consultation;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import jakarta.ejb.SessionContext;
import jakarta.persistence.EntityManager;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import java.security.Principal;
import java.util.Set;
import ma.upf.medicare.patient.Patient;
import ma.upf.medicare.security.ControleAcces;
import org.junit.jupiter.api.Test;

class ConsultationServiceTest {
    private ConsultationDTO dto(String code) {
        return new ConsultationDTO(1L, "Toux", "RAS", 37.5, 12, 8, 70, 60.0, code);
    }

    @Test
    @SuppressWarnings("unchecked")
    void enregistreUnCompteRenduValide() {
        ConsultationService service = new ConsultationService();
        service.em = mock(EntityManager.class);
        service.ctx = mock(SessionContext.class);
        service.validator = mock(Validator.class);
        service.acces = mock(ControleAcces.class);
        service.referentiel = mock(ReferentielCache.class);
        service.dossiers = mock(ma.upf.medicare.dossier.DossierService.class);
        when(service.referentiel.codeConnu("J00")).thenReturn(true);
        Principal medecin = () -> "medecin1";
        when(service.ctx.getCallerPrincipal()).thenReturn(medecin);

        assertThrows(ConsultationException.class, () -> service.creer(dto("XXX")));
        assertThrows(ConsultationException.class, () -> service.creer(dto("J00")));
        when(service.em.find(Patient.class, 1L)).thenReturn(mock(Patient.class));
        service.creer(dto("J00"));

        verify(service.em).persist(any(Consultation.class));
        verify(service.dossiers).ajouterPathologie(1L, "J00");

        ConstraintViolation<ConsultationDTO> erreur = mock(ConstraintViolation.class);
        ConsultationDTO vide = dto("");
        when(service.validator.validate(vide)).thenReturn(Set.of(erreur));
        assertThrows(ConsultationException.class, () -> service.creer(vide));

        Consultation c = new Consultation();
        c.avantInsertion();
        assertNotNull(c.date);
    }
}
