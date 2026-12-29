package ma.upf.medicare.dossier;

import java.util.List;

public record DossierDTO(Long patientId, String groupeSanguin,
        List<String> antecedents, List<String> allergies, List<String> traitements,
        List<String> pathologies) {
}