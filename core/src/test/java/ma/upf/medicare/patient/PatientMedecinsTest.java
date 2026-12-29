package ma.upf.medicare.patient;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import java.util.List;
import ma.upf.medicare.personnel.Medecin;
import org.junit.jupiter.api.Test;

class PatientMedecinsTest {
    @Test
    @SuppressWarnings("unchecked")
    void listeLesMedecinsAvecLeurNomComplet() {
        PatientService service = new PatientService();
        service.em = mock(EntityManager.class);
        Medecin medecin = mock(Medecin.class);
        when(medecin.getId()).thenReturn(2L);
        when(medecin.getNomComplet()).thenReturn("Sara Alami");
        TypedQuery<Medecin> requete = mock(TypedQuery.class, RETURNS_SELF);
        when(requete.getResultList()).thenReturn(List.of(medecin));
        when(service.em.createQuery(anyString(), eq(Medecin.class))).thenReturn(requete);

        var medecins = service.medecins();

        assertEquals(2L, medecins.get(0).getId());
        assertEquals("Sara Alami", medecins.get(0).getLibelle());
        assertEquals("null", String.valueOf(new Medecin().getNomComplet()));
    }
}
