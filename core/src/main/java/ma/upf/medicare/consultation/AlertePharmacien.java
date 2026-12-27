package ma.upf.medicare.consultation;

import java.util.List;

public record AlertePharmacien(Long ordonnanceId, List<String> conflits, String justification) {
}
