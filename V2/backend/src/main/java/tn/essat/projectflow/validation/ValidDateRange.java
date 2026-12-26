package tn.essat.projectflow.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Vérifie que la date de fin d'un objet {@link DateRange} n'est pas antérieure à sa date de début.
 */
@Documented
@Constraint(validatedBy = DateRangeValidator.class)
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidDateRange {

    String message() default "La date limite doit être postérieure ou égale à la date de début";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
