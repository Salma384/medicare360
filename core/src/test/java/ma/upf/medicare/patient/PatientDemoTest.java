package ma.upf.medicare.patient;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import ma.upf.medicare.personnel.Medecin;
import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class PatientDemoTest {
    @Test
    @SuppressWarnings("unchecked")
    void creeLesDeuxPatients() {
        var demo = new PatientDemo();
        demo.em = mock(EntityManager.class);
        TypedQuery<Long> compte = mock(TypedQuery.class, RETURNS_SELF);
        TypedQuery<Medecin> medecin = mock(TypedQuery.class, RETURNS_SELF);
        doReturn(0L).when(compte).getSingleResult();
        doReturn(new Medecin()).when(medecin).getSingleResult();
        when(demo.em.createNamedQuery("Patient.compterParCin", Long.class)).thenReturn(compte);
        when(demo.em.createQuery(anyString(), eq(Medecin.class))).thenReturn(medecin);
        demo.charger();
        verify(demo.em, times(200)).persist(any(Patient.class));
    }
}
