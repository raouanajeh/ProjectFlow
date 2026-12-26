package tn.essat.projectflow.validation;

import java.time.LocalDate;

/** Objet possédant une période (date de début et date de fin). */
public interface DateRange {

    LocalDate rangeStart();

    LocalDate rangeEnd();
}
