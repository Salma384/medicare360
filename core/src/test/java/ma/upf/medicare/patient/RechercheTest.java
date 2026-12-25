package ma.upf.medicare.patient;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;

import jakarta.ejb.SessionContext;
import org.junit.jupiter.api.Test;

class RechercheTest {
    @Test
    void pathologieRefuseeSansRoleSoignant() {
        PatientService service = new PatientService();
        service.ctx = mock(SessionContext.class);
        RechercheDTO r = new RechercheDTO(null, null, null, null, "diabète");

        assertThrows(PatientException.class, () -> service.rechercher(r, 0, 20));
    }
}