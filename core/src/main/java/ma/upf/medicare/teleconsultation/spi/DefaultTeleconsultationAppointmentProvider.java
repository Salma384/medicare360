package ma.upf.medicare.teleconsultation.spi;

import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;
import java.util.Optional;
import ma.upf.medicare.teleconsultation.model.TeleconsultationAutorisationDto;

/**
 * Default CDI fallback used until module E1 provides a concrete appointment provider.
 */
@ApplicationScoped
public class DefaultTeleconsultationAppointmentProvider implements TeleconsultationAppointmentProvider {

    @Override
    public Optional<TeleconsultationAutorisationDto> findAuthorizedAppointment(String rendezVousId, String patientId) {
        return Optional.empty();
    }

    @Override
    public List<TeleconsultationAutorisationDto> findUpcomingForPatient(String patientId) {
        return List.of();
    }
}
