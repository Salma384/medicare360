package ma.upf.medicare.teleconsultation.spi;

import java.util.List;
import java.util.Optional;
import ma.upf.medicare.teleconsultation.model.TeleconsultationAutorisationDto;

/**
 * Integration boundary with module E1 (appointments) to verify that a patient
 * is authorized to join the virtual waiting room for a teleconsultation.
 */
public interface TeleconsultationAppointmentProvider {

    Optional<TeleconsultationAutorisationDto> findAuthorizedAppointment(String rendezVousId, String patientId);

    List<TeleconsultationAutorisationDto> findUpcomingForPatient(String patientId);
}
