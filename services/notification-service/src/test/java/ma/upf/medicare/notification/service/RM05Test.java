package ma.upf.medicare.notification.service;

import ma.upf.medicare.notification.document.Notification;
import ma.upf.medicare.notification.messaging.NotificationListener;
import ma.upf.medicare.notification.messaging.NotificationListener.NotificationEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RM05Test {

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private NotificationListener listener;

    @Test
    void resultatCritique_declencheNotificationPourMedecinPrescripteur() {
        NotificationEvent event = new NotificationEvent(
            "EVT-RM05-1", "ResultatCritiqueDetecte", "MED-42", "Potassium critique 6.8 mmol/L");

        when(notificationService.enregistrer(anyString(), anyString(), anyString(), anyString(), anyString(), anyString()))
            .thenReturn(new Notification("EVT-RM05-1", "MED-42", "ResultatCritiqueDetecte", "t", "m", "IN_APP"));

        listener.onMedicareEvent(event);

        verify(notificationService).enregistrer(
            eq("EVT-RM05-1"),
            eq("MED-42"),
            eq("ResultatCritiqueDetecte"),
            eq("Notification MediCare360 : ResultatCritiqueDetecte"),
            eq("Potassium critique 6.8 mmol/L"),
            eq("IN_APP")
        );
    }

    @Test
    void messageInvalide_sansEventId_estIgnore() {
        listener.onMedicareEvent(new NotificationEvent(null, "ResultatCritiqueDetecte", "MED-42", "msg"));
        verifyNoInteractions(notificationService);
    }
}
