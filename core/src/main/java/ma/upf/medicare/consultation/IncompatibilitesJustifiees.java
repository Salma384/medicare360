package ma.upf.medicare.consultation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = IncompatibilitesValidator.class)
public @interface IncompatibilitesJustifiees {
    String message() default "Médicaments incompatibles : justification obligatoire";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
