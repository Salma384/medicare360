package ma.upf.medicare.teleconsultation.chat.spi;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Alternative;
import java.util.Optional;
import ma.upf.medicare.teleconsultation.chat.model.TeleconsultationSessionDto;

/**
 * Fail-closed fallback provider kept as a CDI @Alternative for isolated unit tests.
 */
@Alternative
@ApplicationScoped
public class DefaultTeleconsultationSessionAccessProvider implements TeleconsultationSessionAccessProvider {

    @Override
    public Optional<TeleconsultationSessionDto> findAuthorizedSession(
            String consultationId,
            String authenticatedUserId,
            String authenticatedRole) {
        return Optional.empty();
    }
}
