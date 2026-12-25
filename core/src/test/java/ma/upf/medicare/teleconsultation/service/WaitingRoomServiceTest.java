package ma.upf.medicare.teleconsultation.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import ma.upf.medicare.teleconsultation.model.PositionAttenteDto;
import ma.upf.medicare.teleconsultation.model.StatutTeleconsultation;
import ma.upf.medicare.teleconsultation.model.TeleconsultationAutorisationDto;
import ma.upf.medicare.teleconsultation.model.WaitingRoomException;
import ma.upf.medicare.teleconsultation.model.WaitingRoomException.ErrorCode;
import ma.upf.medicare.teleconsultation.spi.TeleconsultationAppointmentProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class WaitingRoomServiceTest {

    private static final Instant BASE_TIME = Instant.parse("2026-12-24T10:00:00Z");

    private TeleconsultationAppointmentProvider provider;
    private WaitingRoomService service;

    @BeforeEach
    void setUp() {
        provider = mock(TeleconsultationAppointmentProvider.class);
        Clock fixedClock = Clock.fixed(BASE_TIME, ZoneOffset.UTC);
        service = new WaitingRoomService(provider, fixedClock, 15L);
    }

    @Test
    void ordersPatientsDeterministicallyAndComputesPositionAndEstimate() {
        stubRdv("rdv-2", "pat-2", "med-1", BASE_TIME.plusSeconds(1800));
        stubRdv("rdv-1", "pat-1", "med-1", BASE_TIME.plusSeconds(900));

        // pat-2 joins first, but pat-1 has an earlier scheduled slot
        service.rejoindreFile("pat-2", "rdv-2");
        service.rejoindreFile("pat-1", "rdv-1");

        PositionAttenteDto pos1 = service.consulterPosition("pat-1", "rdv-1");
        PositionAttenteDto pos2 = service.consulterPosition("pat-2", "rdv-2");

        assertEquals(1, pos1.position());
        assertEquals(0, pos1.patientsDevant());
        assertEquals(0L, pos1.tempsAttenteEstimeMinutes());

        assertEquals(2, pos2.position());
        assertEquals(1, pos2.patientsDevant());
        assertEquals(15L, pos2.tempsAttenteEstimeMinutes());
        assertEquals(2, pos2.tailleFile());
    }

    @Test
    void separatesQueuesByDoctorIndependently() {
        stubRdv("rdv-a1", "pat-1", "med-A", BASE_TIME);
        stubRdv("rdv-a2", "pat-2", "med-A", BASE_TIME.plusSeconds(600));
        stubRdv("rdv-b1", "pat-3", "med-B", BASE_TIME);

        service.rejoindreFile("pat-1", "rdv-a1");
        service.rejoindreFile("pat-2", "rdv-a2");
        PositionAttenteDto posB1 = service.rejoindreFile("pat-3", "rdv-b1");

        assertEquals(1, posB1.position());
        assertEquals(1, posB1.tailleFile());
        assertEquals(0L, posB1.tempsAttenteEstimeMinutes());
        assertEquals(2, service.consulterPosition("pat-2", "rdv-a2").position());
    }

    @Test
    void preventsDuplicateJoinForSameAppointmentOrSameDoctor() {
        stubRdv("rdv-1", "pat-1", "med-1", BASE_TIME);
        stubRdv("rdv-2", "pat-1", "med-1", BASE_TIME.plusSeconds(900));

        service.rejoindreFile("pat-1", "rdv-1");

        WaitingRoomException sameRdvEx = assertThrows(
                WaitingRoomException.class,
                () -> service.rejoindreFile("pat-1", "rdv-1"));
        assertEquals(ErrorCode.DEJA_DANS_FILE, sameRdvEx.getErrorCode());

        WaitingRoomException sameDoctorEx = assertThrows(
                WaitingRoomException.class,
                () -> service.rejoindreFile("pat-1", "rdv-2"));
        assertEquals(ErrorCode.DEJA_DANS_FILE, sameDoctorEx.getErrorCode());
    }

    @Test
    void recalculatesPositionsWhenFirstPatientLeaves() {
        stubRdv("rdv-1", "pat-1", "med-1", BASE_TIME);
        stubRdv("rdv-2", "pat-2", "med-1", BASE_TIME.plusSeconds(600));

        service.rejoindreFile("pat-1", "rdv-1");
        service.rejoindreFile("pat-2", "rdv-2");

        PositionAttenteDto left = service.quitterFile("pat-1", "rdv-1");
        assertEquals(StatutTeleconsultation.ANNULEE, left.statut());
        assertEquals(0, left.position());

        PositionAttenteDto pos2 = service.consulterPosition("pat-2", "rdv-2");
        assertEquals(1, pos2.position());
        assertEquals(0, pos2.patientsDevant());
        assertEquals(1, pos2.tailleFile());
        assertEquals(0L, pos2.tempsAttenteEstimeMinutes());
    }

    @Test
    void handlesFullDoctorLifecycleAndAddsOngoingDurationToWaitingEstimate() {
        stubRdv("rdv-1", "pat-1", "med-1", BASE_TIME);
        stubRdv("rdv-2", "pat-2", "med-1", BASE_TIME.plusSeconds(600));

        service.rejoindreFile("pat-1", "rdv-1");
        service.rejoindreFile("pat-2", "rdv-2");

        PositionAttenteDto ready = service.marquerMedecinPret("med-1", "rdv-1");
        assertEquals(StatutTeleconsultation.MEDECIN_PRET, ready.statut());
        assertEquals(0L, ready.tempsAttenteEstimeMinutes());

        PositionAttenteDto inProgress = service.demarrerConsultation("med-1", "rdv-1");
        assertEquals(StatutTeleconsultation.EN_COURS, inProgress.statut());

        // pat-2 is now position 1 in queue, but med-1 has rdv-1 EN_COURS -> +15 min wait
        PositionAttenteDto pos2 = service.consulterPosition("pat-2", "rdv-2");
        assertEquals(1, pos2.position());
        assertEquals(0, pos2.patientsDevant());
        assertEquals(15L, pos2.tempsAttenteEstimeMinutes());

        PositionAttenteDto done = service.terminerConsultation("med-1", "rdv-1");
        assertEquals(StatutTeleconsultation.TERMINEE, done.statut());
        assertEquals(0L, service.consulterPosition("pat-2", "rdv-2").tempsAttenteEstimeMinutes());
    }

    @Test
    void rejectsUnauthorizedAccessAndInvalidTransitions() {
        stubRdv("rdv-1", "pat-1", "med-1", BASE_TIME);
        service.rejoindreFile("pat-1", "rdv-1");

        WaitingRoomException otherPatient = assertThrows(
                WaitingRoomException.class,
                () -> service.consulterPosition("pat-other", "rdv-1"));
        assertEquals(ErrorCode.NON_AUTORISE, otherPatient.getErrorCode());

        WaitingRoomException notTeleconsult = assertThrows(
                WaitingRoomException.class,
                () -> {
                    when(provider.findAuthorizedAppointment("rdv-phys", "pat-1"))
                            .thenReturn(Optional.of(new TeleconsultationAutorisationDto(
                                    "rdv-phys", "pat-1", "med-1", "Dr. A", "Cardio",
                                    BASE_TIME, false, false)));
                    service.rejoindreFile("pat-1", "rdv-phys");
                });
        assertEquals(ErrorCode.NON_AUTORISE, notTeleconsult.getErrorCode());

        WaitingRoomException invalidTransition = assertThrows(
                WaitingRoomException.class,
                () -> service.terminerConsultation("med-1", "rdv-1"));
        assertEquals(ErrorCode.STATUT_INVALIDE, invalidTransition.getErrorCode());
    }

    @Test
    void preventsMultipleSimultaneousInProgressConsultationsForSameDoctor() {
        stubRdv("rdv-1", "pat-1", "med-1", BASE_TIME);
        stubRdv("rdv-2", "pat-2", "med-1", BASE_TIME.plusSeconds(600));

        service.rejoindreFile("pat-1", "rdv-1");
        service.rejoindreFile("pat-2", "rdv-2");
        service.demarrerConsultation("med-1", "rdv-1");

        WaitingRoomException secondStart = assertThrows(
                WaitingRoomException.class,
                () -> service.demarrerConsultation("med-1", "rdv-2"));
        assertEquals(ErrorCode.STATUT_INVALIDE, secondStart.getErrorCode());
    }

    @Test
    void handlesEmptyQueueAndMissingAppointment() {
        when(provider.findAuthorizedAppointment(anyString(), anyString())).thenReturn(Optional.empty());

        WaitingRoomException missing = assertThrows(
                WaitingRoomException.class,
                () -> service.consulterPosition("pat-1", "rdv-missing"));
        assertEquals(ErrorCode.ABSENT_DE_FILE, missing.getErrorCode());

        WaitingRoomException joinMissing = assertThrows(
                WaitingRoomException.class,
                () -> service.rejoindreFile("pat-1", "rdv-missing"));
        assertEquals(ErrorCode.RENDEZ_VOUS_INTROUVABLE, joinMissing.getErrorCode());
    }

    @Test
    void supportsConcurrentJoinsWithoutLosingOrDuplicatingPositions() throws Exception {
        int count = 20;
        for (int i = 0; i < count; i++) {
            stubRdv("rdv-" + i, "pat-" + i, "med-concurrent", BASE_TIME);
        }

        ExecutorService pool = Executors.newFixedThreadPool(8);
        try {
            List<Callable<PositionAttenteDto>> tasks = java.util.stream.IntStream.range(0, count)
                    .mapToObj(i -> (Callable<PositionAttenteDto>) () ->
                            service.rejoindreFile("pat-" + i, "rdv-" + i))
                    .toList();
            List<Future<PositionAttenteDto>> futures = pool.invokeAll(tasks);
            for (Future<PositionAttenteDto> f : futures) {
                f.get();
            }
        } finally {
            pool.shutdownNow();
        }

        Set<Integer> positions = new HashSet<>();
        for (int i = 0; i < count; i++) {
            PositionAttenteDto dto = service.consulterPosition("pat-" + i, "rdv-" + i);
            assertEquals(count, dto.tailleFile());
            positions.add(dto.position());
        }
        assertEquals(count, positions.size());
        assertTrue(positions.contains(1));
        assertTrue(positions.contains(count));
    }

    private void stubRdv(String rdvId, String patientId, String medecinId, Instant heurePrevue) {
        when(provider.findAuthorizedAppointment(rdvId, patientId))
                .thenReturn(Optional.of(new TeleconsultationAutorisationDto(
                        rdvId, patientId, medecinId, "Dr. " + medecinId, "Médecine générale",
                        heurePrevue, true, false)));
    }
}
