package tn.essat.projectflow.validation;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import tn.essat.projectflow.dto.project.ProjectRequest;

class DateRangeValidatorTest {

    private final DateRangeValidator validator = new DateRangeValidator();

    @Test
    void acceptsDeadlineAfterOrEqualStart() {
        LocalDate start = LocalDate.of(2027, 1, 1);
        assertThat(validator.isValid(new ProjectRequest("P", null, start, start, null), null)).isTrue();
        assertThat(validator.isValid(new ProjectRequest("P", null, start, start.plusDays(1), null), null)).isTrue();
    }

    @Test
    void rejectsDeadlineBeforeStart() {
        LocalDate start = LocalDate.of(2027, 1, 10);
        assertThat(validator.isValid(new ProjectRequest("P", null, start, start.minusDays(1), null), null)).isFalse();
    }

    @Test
    void ignoresMissingDates() {
        assertThat(validator.isValid(new ProjectRequest("P", null, null, LocalDate.now(), null), null)).isTrue();
        assertThat(validator.isValid(null, null)).isTrue();
    }
}
