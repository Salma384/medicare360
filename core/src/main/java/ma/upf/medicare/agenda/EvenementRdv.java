package ma.upf.medicare.agenda;

import java.time.LocalDateTime;

public record EvenementRdv(String type, Long patientId, LocalDateTime debut) {
}
