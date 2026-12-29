package ma.upf.medicare.admin;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.RETURNS_SELF;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import ma.upf.medicare.personnel.Infirmier;
import ma.upf.medicare.personnel.Medecin;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@SuppressWarnings("unchecked")
class CreationSoignantTest {
    private final UtilisateurService service = new UtilisateurService();
    private final TypedQuery<Long> compte = mock(TypedQuery.class, RETURNS_SELF);

    @BeforeEach
    void preparer() {
        service.keycloak = mock(KeycloakAdmin.class);
        service.em = mock(EntityManager.class);
        when(service.em.createQuery(anyString(), eq(Long.class))).thenReturn(compte);
        doReturn(0L).when(compte).getSingleResult();
    }

    private void creer(String role, String affectation) {
        service.creer("Soignant1", "A", "B", "a@b.ma", "motdepasse-long", role, affectation);
    }

    @Test
    void creeLaFicheAvecLeCompte() {
        creer("INFIRMIER", "Cardiologie");
        creer("MEDECIN", "Cardiologie");

        verify(service.em).persist(any(Infirmier.class));
        verify(service.em).persist(any(Medecin.class));
        verify(service.keycloak).creer("soignant1", "A", "B", "a@b.ma", "motdepasse-long", "INFIRMIER");
    }

    @Test
    void exigeLAffectationEtUnIdentifiantLibre() {
        assertThrows(IllegalArgumentException.class, () -> creer("INFIRMIER", " "));

        doReturn(1L).when(compte).getSingleResult();
        assertThrows(IllegalArgumentException.class, () -> creer("MEDECIN", "Cardiologie"));

        verify(service.keycloak, never()).creer(anyString(), anyString(), anyString(),
                anyString(), anyString(), anyString());
    }
}
