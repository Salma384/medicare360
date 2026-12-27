package ma.upf.medicare.dossier;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import java.util.List;
import ma.upf.medicare.security.ControleAcces;
import org.junit.jupiter.api.Test;

class DossierServiceTest {
    @Test
    @SuppressWarnings("unchecked")
    void ajouteUnePathologieUneSeuleFoisEtLaRestitue() {
        DossierService service = new DossierService();
        service.em = mock(EntityManager.class);
        service.acces = mock(ControleAcces.class);
        DossierMedical dossier = new DossierMedical();
        TypedQuery<DossierMedical> requete = mock(TypedQuery.class);
        when(service.em.createQuery(anyString(), eq(DossierMedical.class))).thenReturn(requete);
        when(requete.setParameter("id", 1L)).thenReturn(requete);
        when(requete.getResultList()).thenReturn(List.of(dossier));
        when(service.em.find(Pathologie.class, "J00")).thenReturn(new Pathologie("J00", "Rhume"));

        service.ajouterPathologie(1L, "J00");
        service.ajouterPathologie(1L, "J00");

        assertEquals(List.of("Rhume"), service.consulter(1L).pathologies());
        verify(service.acces, times(3)).verifier(1L);
    }
}
