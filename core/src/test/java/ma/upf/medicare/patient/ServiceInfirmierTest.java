package ma.upf.medicare.patient;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.RETURNS_SELF;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import jakarta.ejb.SessionContext;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import org.junit.jupiter.api.Test;

@SuppressWarnings("unchecked")
class ServiceInfirmierTest {

    @Test
    void lAdminAffecteUnService() {
        var service = new PatientService();
        service.em = mock(EntityManager.class);
        Patient patient = new Patient();
        when(service.em.find(Patient.class, 1L)).thenReturn(patient);

        service.affecterService(1L, " Urgences ");

        assertEquals("Urgences", patient.service);
        assertThrows(PatientException.class, () -> service.affecterService(1L, " "));
    }

    @Test
    void laRechercheDUnInfirmierEstFiltree() {
        var service = new PatientService();
        service.em = mock(EntityManager.class);
        service.ctx = mock(SessionContext.class);
        when(service.ctx.isCallerInRole("INFIRMIER")).thenReturn(true);
        when(service.ctx.getCallerPrincipal()).thenReturn(() -> "infirmier1");
        CriteriaBuilder cb = mock(CriteriaBuilder.class, RETURNS_DEEP_STUBS);
        when(service.em.getCriteriaBuilder()).thenReturn(cb);
        TypedQuery<Patient> resultat = mock(TypedQuery.class, RETURNS_SELF);
        doReturn(resultat).when(service.em).createQuery(any(CriteriaQuery.class));

        service.rechercher(new RechercheDTO(null, null, null, null, null), 0, 20);

        verify(service.ctx).getCallerPrincipal();
    }

    @Test
    void completeLeServiceDUnPatientExistant() {
        var demo = new PatientDemo();
        demo.em = mock(EntityManager.class);
        TypedQuery<Long> compte = mock(TypedQuery.class, RETURNS_SELF);
        doReturn(1L).when(compte).getSingleResult();
        when(demo.em.createNamedQuery("Patient.compterParCin", Long.class)).thenReturn(compte);
        Query maj = mock(Query.class, RETURNS_SELF);
        when(demo.em.createQuery(anyString())).thenReturn(maj);

        demo.charger();

        verify(demo.em).createQuery("UPDATE Patient p SET p.login = 'patient1' "
                + "WHERE p.cin = 'DEMO-A' AND p.login IS NULL");
    }
}
