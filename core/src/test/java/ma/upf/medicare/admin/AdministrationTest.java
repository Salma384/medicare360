package ma.upf.medicare.admin;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AdministrationTest {
    @Test
    void ajouteCliniqueEtService() {
        var service = new AdministrationService();
        service.em = mock(EntityManager.class);
        when(service.em.find(Clinique.class, 1L)).thenReturn(new Clinique());
        service.ajouterClinique("Clinique Test", "Fès");
        service.ajouterService(1L, "Radiologie");
        verify(service.em).persist(any(Clinique.class));
        verify(service.em).persist(any(ServiceMedical.class));
        assertThrows(IllegalArgumentException.class, () -> service.ajouterClinique(" ", "Fès"));
        assertThrows(IllegalArgumentException.class, () -> service.ajouterService(9L, "X"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void chargeTroisCliniques() {
        var demo = new CliniqueDemo();
        demo.em = mock(EntityManager.class);
        TypedQuery<Long> compte = mock(TypedQuery.class);
        when(compte.getSingleResult()).thenReturn(0L);
        when(demo.em.createQuery(anyString(), eq(Long.class))).thenReturn(compte);
        demo.charger();
        verify(demo.em, times(3)).persist(any(Clinique.class));
    }
}
