package ma.upf.medicare.lab.service;

import ma.upf.medicare.lab.entity.DemandeAnalyse;
import ma.upf.medicare.lab.entity.OutboxEvent;
import ma.upf.medicare.lab.entity.ResultatAnalyse;
import ma.upf.medicare.lab.enums.NiveauResultat;
import ma.upf.medicare.lab.enums.StatutAnalyse;
import ma.upf.medicare.lab.repository.DemandeAnalyseRepository;
import ma.upf.medicare.lab.repository.OutboxEventRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RM05Test {

    @Mock
    private DemandeAnalyseRepository demandes;

    @Mock
    private OutboxEventRepository outbox;

    @Test
    void resultatNormal_pasEvenementCritique() {
        DemandeAnalyse d = new DemandeAnalyse("ANA-1", "PAT-1", "MED-1", "CONS-1");
        d.setStatut(StatutAnalyse.EN_ANALYSE);
        when(demandes.findById(1L)).thenReturn(Optional.of(d));

        AnalyseService service = new AnalyseService(demandes, outbox);
        ResultatAnalyse res = service.saisirResultat(1L, "GLY", new BigDecimal("0.95"), "g/L",
            new BigDecimal("0.70"), new BigDecimal("1.10"), new BigDecimal("0.40"), new BigDecimal("2.50"), "RAS");

        assertEquals(NiveauResultat.NORMAL, res.getNiveau());
        verify(outbox, never()).save(any());
    }

    @Test
    void resultatAnormalNonCritique_pasEvenementCritique() {
        DemandeAnalyse d = new DemandeAnalyse("ANA-1B", "PAT-1", "MED-1", "CONS-1");
        d.setStatut(StatutAnalyse.EN_ANALYSE);
        when(demandes.findById(1L)).thenReturn(Optional.of(d));

        AnalyseService service = new AnalyseService(demandes, outbox);
        ResultatAnalyse res = service.saisirResultat(1L, "GLY", new BigDecimal("1.40"), "g/L",
            new BigDecimal("0.70"), new BigDecimal("1.10"), new BigDecimal("0.40"), new BigDecimal("2.50"), "Surveiller");

        assertEquals(NiveauResultat.ANORMAL_NON_CRITIQUE, res.getNiveau());
        verify(outbox, never()).save(any());
    }

    @Test
    void resultatCritiqueHaut_emetEvenementRM05() {
        DemandeAnalyse d = new DemandeAnalyse("ANA-2", "PAT-1", "MED-99", "CONS-1");
        d.setStatut(StatutAnalyse.EN_ANALYSE);
        when(demandes.findById(1L)).thenReturn(Optional.of(d));

        AnalyseService service = new AnalyseService(demandes, outbox);
        ResultatAnalyse res = service.saisirResultat(1L, "GLY", new BigDecimal("3.20"), "g/L",
            new BigDecimal("0.70"), new BigDecimal("1.10"), new BigDecimal("0.40"), new BigDecimal("2.50"), "Urgent");

        assertEquals(NiveauResultat.CRITIQUE_HAUT, res.getNiveau());
        verify(outbox, times(1)).save(any(OutboxEvent.class));
    }

    @Test
    void resultatCritiqueBas_emetEvenementRM05() {
        DemandeAnalyse d = new DemandeAnalyse("ANA-3", "PAT-1", "MED-99", "CONS-1");
        d.setStatut(StatutAnalyse.EN_ANALYSE);
        when(demandes.findById(1L)).thenReturn(Optional.of(d));

        AnalyseService service = new AnalyseService(demandes, outbox);
        ResultatAnalyse res = service.saisirResultat(1L, "GLY", new BigDecimal("0.30"), "g/L",
            new BigDecimal("0.70"), new BigDecimal("1.10"), new BigDecimal("0.40"), new BigDecimal("2.50"), "Hypoglycémie");

        assertEquals(NiveauResultat.CRITIQUE_BAS, res.getNiveau());
        verify(outbox, times(1)).save(any(OutboxEvent.class));
    }

    @Test
    void valeurExacteLimiteCritique_nonCritique() {
        DemandeAnalyse d = new DemandeAnalyse("ANA-4", "PAT-1", "MED-1", "CONS-1");
        d.setStatut(StatutAnalyse.EN_ANALYSE);
        when(demandes.findById(1L)).thenReturn(Optional.of(d));

        AnalyseService service = new AnalyseService(demandes, outbox);
        ResultatAnalyse res = service.saisirResultat(1L, "GLY", new BigDecimal("2.50"), "g/L",
            new BigDecimal("0.70"), new BigDecimal("1.10"), new BigDecimal("0.40"), new BigDecimal("2.50"), "Limite");

        assertEquals(NiveauResultat.ANORMAL_NON_CRITIQUE, res.getNiveau());
        verify(outbox, never()).save(any());
    }

    @Test
    void transitionInterdite_sautEtape_leveException() {
        DemandeAnalyse d = new DemandeAnalyse("ANA-5", "PAT-1", "MED-1", "CONS-1");
        when(demandes.findById(1L)).thenReturn(Optional.of(d));

        AnalyseService service = new AnalyseService(demandes, outbox);
        assertThrows(IllegalStateException.class, () -> service.demarrerAnalyse(1L));
    }

    @Test
    void validationSansResultats_leveException() {
        DemandeAnalyse d = new DemandeAnalyse("ANA-6", "PAT-1", "MED-1", "CONS-1");
        d.setStatut(StatutAnalyse.EN_ANALYSE);
        when(demandes.findById(1L)).thenReturn(Optional.of(d));

        AnalyseService service = new AnalyseService(demandes, outbox);
        assertThrows(IllegalStateException.class, () -> service.valider(1L));
    }

    @Test
    void receptionIdempotente_memeReference_retourneExistante() {
        DemandeAnalyse existante = new DemandeAnalyse("ANA-IDEM", "PAT-1", "MED-1", "CONS-1");
        when(demandes.findByReferenceDemande("ANA-IDEM")).thenReturn(Optional.of(existante));

        AnalyseService service = new AnalyseService(demandes, outbox);
        DemandeAnalyse res = service.recevoirDemande("ANA-IDEM", "PAT-1", "MED-1", "CONS-1");

        assertSame(existante, res);
        verify(demandes, never()).save(any());
    }
}
