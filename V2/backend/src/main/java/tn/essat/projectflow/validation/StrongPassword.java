package tn.essat.projectflow.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Contrainte composée de la politique de mot de passe (8 à 72 caractères, une lettre et un chiffre),
 * réutilisée par l'inscription, la création de compte et le changement de mot de passe.
 */
@Documented
@NotBlank(message = "Le mot de passe est obligatoire")
@Size(min = PasswordPolicy.MIN_LENGTH, max = PasswordPolicy.MAX_LENGTH,
        message = "Le mot de passe doit contenir entre 8 et 72 caractères")
@Pattern(regexp = PasswordPolicy.PATTERN, message = PasswordPolicy.MESSAGE)
@Constraint(validatedBy = {})
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface StrongPassword {

    String message() default PasswordPolicy.MESSAGE;

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
