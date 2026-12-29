package ma.upf.medicare.personnel;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class PersonnelDemoTest {
    @Test
    @SuppressWarnings("unchecked")
    void creeLesDeuxMedecins() {
        var demo = new PersonnelDemo();
        demo.em = mock(EntityManager.class);
        TypedQuery<Long> requete = mock(TypedQuery.class, RETURNS_SELF);
        doReturn(0L).when(requete).getSingleResult();
        when(demo.em.createQuery(anyString(), eq(Long.class))).thenReturn(requete);
        demo.charger();
        verify(demo.em, times(10)).persist(any(Medecin.class));
    }
}
