package ma.upf.medicare.admin;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@SuppressWarnings("unchecked")
class AdministrationListesTest {
    @Test
    void listeLesCliniquesEtLesServices() {
        var service = new AdministrationService();
        service.em = mock(EntityManager.class);
        TypedQuery<Clinique> cliniques = mock(TypedQuery.class);
        TypedQuery<ServiceMedical> services = mock(TypedQuery.class);
        when(service.em.createQuery(anyString(), eq(Clinique.class))).thenReturn(cliniques);
        when(service.em.createQuery(anyString(), eq(ServiceMedical.class))).thenReturn(services);
        assertTrue(service.cliniques().isEmpty());
        assertTrue(service.services().isEmpty());
    }

    @Test
    void neRechargePasDesCliniquesExistantes() {
        var demo = new CliniqueDemo();
        demo.em = mock(EntityManager.class);
        TypedQuery<Long> compte = mock(TypedQuery.class);
        when(compte.getSingleResult()).thenReturn(3L);
        when(demo.em.createQuery(anyString(), eq(Long.class))).thenReturn(compte);
        demo.charger();
        verify(demo.em, never()).persist(any());
    }
}
