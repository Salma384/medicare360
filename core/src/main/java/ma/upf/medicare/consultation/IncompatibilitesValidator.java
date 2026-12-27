package ma.upf.medicare.consultation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class IncompatibilitesValidator
        implements ConstraintValidator<IncompatibilitesJustifiees, DemandeOrdonnance> {

    @Override
    public boolean isValid(DemandeOrdonnance d, ConstraintValidatorContext contexte) {
        if (d == null || d.lignes() == null) {
            return true;
        }
        return d.conflits().isEmpty()
                || (d.justification() != null && !d.justification().isBlank());
    }
}
