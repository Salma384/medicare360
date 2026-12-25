package ma.upf.medicare.teleconsultation.chat.spi;

import jakarta.ejb.EJB;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.Optional;
import ma.upf.medicare.teleconsultation.model.StatutTeleconsultation;
import ma.upf.medicare.teleconsultation.chat.model.TeleconsultationSessionDto;
import ma.upf.medicare.teleconsultation.service.WaitingRoomService;

/**
 * Connects F-29 teleconsultation chat access verification to F-28's WaitingRoomService.
 * Only allows active chat (active == true) when the teleconsultation status is EN_COURS
 * and the authenticated MEDECIN or PATIENT matches the waiting room entry.
 */
@ApplicationScoped
public class WaitingRoomSessionAccessProvider implements TeleconsultationSessionAccessProvider {

    @EJB
    private WaitingRoomService waitingRoomService;

    public WaitingRoomSessionAccessProvider() {
    }

    public WaitingRoomSessionAccessProvider(WaitingRoomService waitingRoomService) {
        this.waitingRoomService = waitingRoomService;
    }

    @Override
    public Optional<TeleconsultationSessionDto> findAuthorizedSession(
            String consultationId,
            String authenticatedUserId,
            String authenticatedRole) {
        if (waitingRoomService == null) {
            return Optional.empty();
        }
        return waitingRoomService
                .findEntryForParticipant(consultationId, authenticatedUserId, authenticatedRole)
                .map(entry -> new TeleconsultationSessionDto(
                        entry.rendezVousId(),
                        entry.rendezVousId(),
                        entry.patientId(),
                        entry.patientId(),
                        entry.medecinId(),
                        entry.medecinNom(),
                        entry.statut() == StatutTeleconsultation.EN_COURS
                ));
    }
}
