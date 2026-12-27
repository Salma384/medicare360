package ma.upf.medicare.agenda;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import jakarta.ejb.SessionContext;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import java.security.Principal;
import java.time.LocalDateTime;
import java.util.List;
import ma.upf.medicare.patient.Patient;
import ma.upf.medicare.security.AccesRefuseException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PortailRendezVousTest {
    private final EntityManager em = mock(EntityManager.class);
    private final SessionContext ctx = mock(SessionContext.class);
    private final Patient moi = mock(Patient.class);
    private final PortailRendezVous portail = new PortailRendezVous();

    @BeforeEach
    void preparer() {
        portail.em = em;
        portail.ctx = ctx;
        Principal compte = () -> "patient1";
        when(ctx.getCallerPrincipal()).thenReturn(compte);
        when(moi.getId()).thenReturn(1L);
    }

    @SuppressWarnings("unchecked")
    private <T> void resultat(Class<T> type, List<T> valeurs) {
        TypedQuery<T> q = mock(TypedQuery.class, RETURNS_SELF);
        when(q.getResultList()).thenReturn(valeurs);
        when(em.createQuery(anyString(), eq(type))).thenReturn(q);
    }

    @Test
    void unPatientNagitQueSurSaFiche() {
        when(ctx.isCallerInRole("PATIENT")).thenReturn(true);
        resultat(Patient.class, List.of(moi));
        Patient autre = mock(Patient.class);
        when(autre.getId()).thenReturn(2L);

        assertEquals(1L, portail.patientCible(2L));
        assertDoesNotThrow(() -> Proprietaire.verifier(em, ctx, moi));
        assertThrows(AccesRefuseException.class, () -> Proprietaire.verifier(em, ctx, autre));

        resultat(Patient.class, List.of());
        assertThrows(AgendaException.class, () -> portail.patientCible(null));
    }

    @Test
    void listeRendezVousPropositionsEtSpecialites() {
        Creneau c = new Creneau();
        c.debut = LocalDateTime.of(2027, 1, 5, 9, 30);
        RendezVous r = new RendezVous();
        r.creneau = c;
        r.confirme = true;
        AttenteRendezVous a = new AttenteRendezVous();
        a.creneauPropose = c;
        resultat(RendezVous.class, List.of(r));
        resultat(AttenteRendezVous.class, List.of(a));
        resultat(String.class, List.of("Cardiologie"));

        assertEquals("05/01/2027 09:30 ✓", portail.rendezVous(3L).get(0).getLibelle());
        assertEquals("05/01/2027 09:30", portail.propositions(3L).get(0).getLibelle());
        assertEquals(List.of("Cardiologie"), portail.specialites());
    }

    @Test
    void retrouveLeMedecinConnecte() {
        resultat(Long.class, List.of(7L));
        assertEquals(7L, portail.medecinConnecte());

        resultat(Long.class, List.of());
        assertThrows(AgendaException.class, portail::medecinConnecte);
    }
}
