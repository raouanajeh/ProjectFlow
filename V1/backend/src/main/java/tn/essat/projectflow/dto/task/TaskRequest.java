package tn.essat.projectflow.dto.task;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import tn.essat.projectflow.entity.TaskPriority;
import tn.essat.projectflow.entity.TaskStatus;

public record TaskRequest(
        @NotBlank(message = "Le titre est obligatoire") @Size(max = 150) String title,
        @Size(max = 4000) String description,
        TaskPriority priority,
        TaskStatus status,
        LocalDate dueDate,
        @NotNull(message = "Le projet est obligatoire") Long projectId,
        Long assigneeId) {
}
