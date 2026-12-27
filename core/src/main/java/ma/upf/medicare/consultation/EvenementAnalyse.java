package ma.upf.medicare.consultation;

import java.util.List;

public record EvenementAnalyse(Long demandeId, Long patientId, List<String> examens) {
}
