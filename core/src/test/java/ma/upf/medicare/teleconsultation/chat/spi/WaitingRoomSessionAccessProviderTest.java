package ma.upf.medicare.teleconsultation.chat.spi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import ma.upf.medicare.teleconsultation.chat.model.TeleconsultationSessionDto;
import ma.upf.medicare.teleconsultation.model.TeleconsultationAutorisationDto;
import ma.upf.medicare.teleconsultation.service.WaitingRoomService;
import ma.upf.medicare.teleconsultation.spi.TeleconsultationAppointmentProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class WaitingRoomSessionAccessProviderTest {

    private static final Instant NOW = Instant.parse("2026-12-25T11:00:00Z");

    private TeleconsultationAppointmentProvider appointmentProvider;
    private WaitingRoomService waitingRoomService;
    private WaitingRoomSessionAccessProvider accessProvider;

    @BeforeEach
    void setUp() {
        appointmentProvider = mock(TeleconsultationAppointmentProvider.class);
        waitingRoomService = new WaitingRoomService(appointmentProvider, Clock.fixed(NOW, ZoneOffset.UTC), 15L);
        accessProvider = new WaitingRoomSessionAccessProvider(waitingRoomService);
    }

    @Test
    void grantsInactiveSessionWhileWaitingAndActiveSessionWhenEnCours() {
        when(appointmentProvider.findAuthorizedAppointment("rdv-1", "patient1"))
                .thenReturn(Optional.of(new TeleconsultationAutorisationDto(
                        "rdv-1", "patient1", "medecin1", "Dr. Bennani", "Cardiologie", NOW, true, false)));

        waitingRoomService.rejoindreFile("patient1", "rdv-1");

        TeleconsultationSessionDto waitingSession = accessProvider
                .findAuthorizedSession("rdv-1", "patient1", "PATIENT")
                .orElseThrow();
        assertFalse(waitingSession.active());

        waitingRoomService.demarrerConsultation("medecin1", "rdv-1");

        TeleconsultationSessionDto patientActive = accessProvider
                .findAuthorizedSession("rdv-1", "patient1", "PATIENT")
                .orElseThrow();
        assertTrue(patientActive.active());
        assertEquals("Dr. Bennani", patientActive.medecinNom());

        TeleconsultationSessionDto doctorActive = accessProvider
                .findAuthorizedSession("rdv-1", "medecin1", "MEDECIN")
                .orElseThrow();
        assertTrue(doctorActive.active());
        assertEquals("patient1", doctorActive.patientId());
    }

    @Test
    void refusesUnauthorizedUsersAndUnknownConsultations() {
        when(appointmentProvider.findAuthorizedAppointment("rdv-1", "patient1"))
                .thenReturn(Optional.of(new TeleconsultationAutorisationDto(
                        "rdv-1", "patient1", "medecin1", "Dr. Bennani", "Cardiologie", NOW, true, false)));
        waitingRoomService.rejoindreFile("patient1", "rdv-1");
        waitingRoomService.demarrerConsultation("medecin1", "rdv-1");

        assertTrue(accessProvider.findAuthorizedSession("rdv-1", "other-patient", "PATIENT").isEmpty());
        assertTrue(accessProvider.findAuthorizedSession("rdv-1", "other-medecin", "MEDECIN").isEmpty());
        assertTrue(accessProvider.findAuthorizedSession("rdv-1", "admin1", "ADMIN").isEmpty());
        assertTrue(accessProvider.findAuthorizedSession("rdv-unknown", "patient1", "PATIENT").isEmpty());
    }
}
