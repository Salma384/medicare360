package ma.upf.medicare.consultation;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import jakarta.jms.TextMessage;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import ma.upf.medicare.audit.AuditService;
import org.junit.jupiter.api.Test;

class SuiviAnalyseMDBTest {
    private TextMessage message(long id, String statut) throws Exception {
        TextMessage m = mock(TextMessage.class);
        when(m.getBody(String.class))
                .thenReturn("{\"demandeId\":" + id + ",\"statut\":\"" + statut + "\"}");
        return m;
    }

    @Test
    void avanceSansReculerEtRefuseUnMessageInvalide() throws Exception {
        SuiviAnalyseMDB mdb = new SuiviAnalyseMDB();
        mdb.em = mock(EntityManager.class);
        mdb.audit = mock(AuditService.class);
        DemandeAnalyse demande = new DemandeAnalyse();
        when(mdb.em.find(DemandeAnalyse.class, 1L, LockModeType.PESSIMISTIC_WRITE)).thenReturn(demande);

        mdb.onMessage(message(1, "VALIDEE"));
        mdb.onMessage(message(1, "PRELEVEE"));

        assertEquals("VALIDEE", demande.statut);
        verify(mdb.audit, times(1)).enregistrer(any());
        TextMessage inconnu = message(1, "PERDUE");
        assertThrows(IllegalArgumentException.class, () -> mdb.onMessage(inconnu));
        TextMessage absent = message(9, "VALIDEE");
        assertThrows(IllegalArgumentException.class, () -> mdb.onMessage(absent));
    }
}
