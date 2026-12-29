package ma.upf.medicare.notification.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailNotificationService {

    private final JavaMailSender mailSender;
    private final String fromAddress;

    public EmailNotificationService(
            JavaMailSender mailSender,
            @Value("${notification.mail.from:noreply@medicare360.local}") String fromAddress) {
        this.mailSender = mailSender;
        this.fromAddress = fromAddress;
    }

    public void envoyerEmail(String destinataireEmail, String sujet, String contenu) {
        if (destinataireEmail == null || destinataireEmail.isBlank()) {
            throw new IllegalArgumentException("Adresse email destinataire obligatoire");
        }
        SimpleMailMessage msg = new SimpleMailMessage();
        msg.setFrom(fromAddress);
        msg.setTo(destinataireEmail);
        msg.setSubject(sujet);
        msg.setText(contenu);
        mailSender.send(msg);
    }
}
