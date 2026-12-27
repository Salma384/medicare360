package ma.upf.medicare.consultation;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import java.util.List;
import ma.upf.medicare.dossier.Pathologie;
import org.junit.jupiter.api.Test;

class ReferentielCacheTest {
    @Test
    @SuppressWarnings("unchecked")
    void chargeLaListeEtRefuseUnCodeInconnu() {
        ReferentielCache cache = new ReferentielCache();
        cache.em = mock(EntityManager.class);
        TypedQuery<Pathologie> requete = mock(TypedQuery.class);
        when(cache.em.createNamedQuery("Pathologie.toutes", Pathologie.class)).thenReturn(requete);
        when(requete.getResultList()).thenReturn(List.of(new Pathologie("J00", "Rhume")));

        cache.charger();

        verify(cache.em, atLeastOnce()).persist(any(Pathologie.class));
        assertTrue(cache.codeConnu("J00"));
        assertFalse(cache.codeConnu("XXX"));
        assertFalse(cache.codeConnu(null));
    }
}
