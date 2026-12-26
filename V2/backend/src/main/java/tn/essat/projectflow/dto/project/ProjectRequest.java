package tn.essat.projectflow.dto.project;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import tn.essat.projectflow.entity.ProjectStatus;
import tn.essat.projectflow.validation.DateRange;
import tn.essat.projectflow.validation.ValidDateRange;

@ValidDateRange
public record ProjectRequest(
        @NotBlank(message = "Le nom du projet est obligatoire") @Size(max = 120) String name,
        @Size(max = 2000) String description,
        @NotNull(message = "La date de début est obligatoire") LocalDate startDate,
        @NotNull(message = "La date limite est obligatoire") LocalDate deadline,
        ProjectStatus status) implements DateRange {

    @Override
    public LocalDate rangeStart() {
        return startDate;
    }

    @Override
    public LocalDate rangeEnd() {
        return deadline;
    }
}
