package ma.upf.medicare.patient;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import jakarta.ejb.SessionContext;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import java.security.Principal;
import java.time.LocalDate;
import java.util.List;
import ma.upf.medicare.personnel.Medecin;
import ma.upf.medicare.security.AccesRefuseException;
import ma.upf.medicare.security.ControleAcces;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PatientsDuMedecinTest {
    private final PatientService service = new PatientService();
    private final PatientDTO dto = new PatientDTO(null, 0, "AB1", "Alami", "Sara",
            LocalDate.of(2000, 1, 1), null, null, null, null, null, false);

    @BeforeEach
    void preparer() {
        service.em = mock(EntityManager.class);
        service.acces = mock(ControleAcces.class);
        service.ctx = mock(SessionContext.class);
        Principal compte = () -> "medecin1";
        when(service.ctx.getCallerPrincipal()).thenReturn(compte);
        when(service.ctx.isCallerInRole("MEDECIN")).thenReturn(true);
    }

    @Test
    void refuseLePatientDunAutreMedecin() {
        doThrow(new AccesRefuseException()).when(service.acces).verifier(2L);

        assertThrows(AccesRefuseException.class, () -> service.consulter(2L));
        assertThrows(AccesRefuseException.class, () -> service.modifier(2L, dto));
        assertThrows(AccesRefuseException.class, () -> service.archiver(2L));
        verify(service.em, never()).find(Patient.class, 2L);
    }

    @Test
    @SuppressWarnings("unchecked")
    void rattacheLeNouveauPatientAuMedecin() {
        TypedQuery<Long> compte = mock(TypedQuery.class, RETURNS_SELF);
        doReturn(0L).when(compte).getSingleResult();
        TypedQuery<Medecin> medecins = mock(TypedQuery.class, RETURNS_SELF);
        Medecin medecin = new Medecin();
        when(medecins.getResultList()).thenReturn(List.of(medecin), List.of());
        when(service.em.createNamedQuery("Patient.compterParCin", Long.class)).thenReturn(compte);
        when(service.em.createQuery(anyString(), eq(Medecin.class))).thenReturn(medecins);

        service.creer(dto);

        verify(service.em).persist(argThat((Patient p) -> p.medecinTraitant == medecin));
        assertThrows(PatientException.class, () -> service.creer(dto));
    }
}
