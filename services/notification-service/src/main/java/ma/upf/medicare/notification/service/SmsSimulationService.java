package ma.upf.medicare.notification.service;

import org.springframework.stereotype.Service;
import java.util.UUID;

@Service
public class SmsSimulationService {

    public String envoyerSmsSimule(String destinataire, String message) {
        if (destinataire == null || destinataire.isBlank() || message == null || message.isBlank()) {
            throw new IllegalArgumentException("Destinataire et message SMS obligatoires");
        }
        return "SMS-SIM-" + UUID.randomUUID();
    }
}
