package ma.upf.medicare.patient;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;

class PatientServiceTest {
    @Test
    void archiverNeSupprimePas() {
        PatientService service = new PatientService();
        service.em = mock(EntityManager.class);
        service.acces = mock(ma.upf.medicare.security.ControleAcces.class);
        Patient p = new Patient();
        when(service.em.find(Patient.class, 1L)).thenReturn(p);

        service.archiver(1L);

        assertTrue(p.archive);
        verify(service.em, never()).remove(any());
    }
}