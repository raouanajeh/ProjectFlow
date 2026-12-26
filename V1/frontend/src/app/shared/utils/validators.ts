import { AbstractControl, ValidationErrors, ValidatorFn } from '@angular/forms';

/** Même règle que le backend : au moins une lettre et un chiffre. */
export const PASSWORD_PATTERN = /^(?=.*[A-Za-z])(?=.*\d).+$/;

/** Vérifie que deux champs d'un groupe ont la même valeur (ex : confirmation du mot de passe). */
export function matchFieldsValidator(field: string, confirmField: string): ValidatorFn {
  return (group: AbstractControl): ValidationErrors | null => {
    const confirmControl = group.get(confirmField);
    const mismatch = group.get(field)?.value !== confirmControl?.value;
    if (!confirmControl) {
      return null;
    }
    const errors = { ...(confirmControl.errors ?? {}) };
    if (mismatch && confirmControl.value) {
      errors['mismatch'] = true;
    } else {
      delete errors['mismatch'];
    }
    confirmControl.setErrors(Object.keys(errors).length > 0 ? errors : null);
    return mismatch ? { mismatch: true } : null;
  };
}

/** Vérifie que la date de fin n'est pas antérieure à la date de début. */
export function dateRangeValidator(startField: string, endField: string): ValidatorFn {
  return (group: AbstractControl): ValidationErrors | null => {
    const start = group.get(startField)?.value as Date | null;
    const end = group.get(endField)?.value as Date | null;
    if (!start || !end) {
      return null;
    }
    return end < start ? { dateRange: true } : null;
  };
}

/** Convertit une date du datepicker en chaîne ISO (yyyy-MM-dd) sans décalage de fuseau. */
export function toIsoDate(date: Date | null | undefined): string | null {
  if (!date) {
    return null;
  }
  const month = String(date.getMonth() + 1).padStart(2, '0');
  const day = String(date.getDate()).padStart(2, '0');
  return `${date.getFullYear()}-${month}-${day}`;
}

/** Convertit une chaîne ISO (yyyy-MM-dd) en Date locale. */
export function fromIsoDate(value: string | null | undefined): Date | null {
  if (!value) {
    return null;
  }
  const [year, month, day] = value.split('-').map(Number);
  return new Date(year, month - 1, day);
}
