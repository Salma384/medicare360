package ma.upf.medicare.teleconsultation.chat.spi;

import java.util.Optional;
import ma.upf.medicare.teleconsultation.chat.model.TeleconsultationSessionDto;

/**
 * Integration boundary with F-28 (WaitingRoomService) and E1 (RendezVous/Consultation)
 * to verify that an authenticated MEDECIN or PATIENT belongs to an active (EN_COURS)
 * teleconsultation before opening or sending messages in the chat.
 */
public interface TeleconsultationSessionAccessProvider {

    Optional<TeleconsultationSessionDto> findAuthorizedSession(
            String consultationId,
            String authenticatedUserId,
            String authenticatedRole);
}
