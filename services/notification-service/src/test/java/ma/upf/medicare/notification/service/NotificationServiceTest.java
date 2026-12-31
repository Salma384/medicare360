package ma.upf.medicare.notification.service;

import ma.upf.medicare.notification.document.Notification;
import ma.upf.medicare.notification.repository.NotificationRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private NotificationRepository repository;

    @Mock
    private JavaMailSender mailSender;

    @Test
    void marquerLue_autreUtilisateur_refuseAcces() {
        Notification n = new Notification("evt-1", "USER-1", "ALERTE", "Titre", "Message", "IN_APP");
        when(repository.findById("notif-1")).thenReturn(Optional.of(n));

        NotificationService service = new NotificationService(repository);
        assertThrows(SecurityException.class, () -> service.marquerLue("notif-1", "USER-2"));
    }

    @Test
    void marquerLue_proprietaire_succes() {
        Notification n = new Notification("evt-1", "USER-1", "ALERTE", "Titre", "Message", "IN_APP");
        when(repository.findById("notif-1")).thenReturn(Optional.of(n));
        when(repository.save(any())).thenAnswer(i -> i.getArgument(0));

        NotificationService service = new NotificationService(repository);
        Notification res = service.marquerLue("notif-1", "USER-1");

        assertTrue(res.isLue());
        assertNotNull(res.getDateLecture());
    }

    @Test
    void enregistrer_idempotence_memeEventId_retourneExistante() {
        Notification existante = new Notification("evt-dup", "USER-1", "STOCK", "Titre", "Msg", "IN_APP");
        when(repository.findByEventId("evt-dup")).thenReturn(Optional.of(existante));

        NotificationService service = new NotificationService(repository);
        Notification res = service.enregistrer("evt-dup", "USER-1", "STOCK", "Titre", "Msg", "IN_APP");

        assertSame(existante, res);
        verify(repository, never()).save(any());
    }

    @Test
    void emailNotificationService_envoieViaJavaMailSender() {
        EmailNotificationService emailService = new EmailNotificationService(mailSender, "noreply@medicare360.local");
        emailService.envoyerEmail("medecin@medicare360.local", "Résultat critique", "Alerte RM-05");
        verify(mailSender, times(1)).send(any(SimpleMailMessage.class));
    }

    @Test
    void smsSimulationService_genereReferenceSimulee() {
        SmsSimulationService smsService = new SmsSimulationService();
        String ref = smsService.envoyerSmsSimule("PAT-1", "Rappel RDV");
        assertTrue(ref.startsWith("SMS-SIM-"));
    }
}
