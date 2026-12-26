package tn.essat.projectflow.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

/** Implémentation de la contrainte {@link ValidDateRange}. */
public class DateRangeValidator implements ConstraintValidator<ValidDateRange, DateRange> {

    @Override
    public boolean isValid(DateRange value, ConstraintValidatorContext context) {
        if (value == null || value.rangeStart() == null || value.rangeEnd() == null) {
            return true;
        }
        return !value.rangeEnd().isBefore(value.rangeStart());
    }
}
