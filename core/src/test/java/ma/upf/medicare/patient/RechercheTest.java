package ma.upf.medicare.patient;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import jakarta.ejb.SessionContext;
import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Predicate;
import org.junit.jupiter.api.Test;

class RechercheTest {
    @Test
    void pathologieRefuseeSansRoleSoignant() {
        PatientService service = new PatientService();
        service.ctx = mock(SessionContext.class);
        RechercheDTO r = new RechercheDTO(null, null, null, null, "diabète");

        assertThrows(PatientException.class, () -> service.rechercher(r, 0, 20));
    }

    @Test
    void chercheDansLesAntecedentsEtLesDiagnostics() {
        PatientService service = new PatientService();
        service.ctx = mock(SessionContext.class);
        when(service.ctx.isCallerInRole("MEDECIN")).thenReturn(true);
        java.security.Principal compte = () -> "medecin1";
        when(service.ctx.getCallerPrincipal()).thenReturn(compte);
        service.em = mock(EntityManager.class, RETURNS_DEEP_STUBS);
        CriteriaBuilder cb = service.em.getCriteriaBuilder();

        service.rechercher(new RechercheDTO(null, null, null, null, "Rhume"), 0, 20);

        // Un OU pour la pathologie, un autre pour limiter aux patients du médecin
        verify(cb, times(2)).or(any(Predicate.class), any(Predicate.class));
    }
}
