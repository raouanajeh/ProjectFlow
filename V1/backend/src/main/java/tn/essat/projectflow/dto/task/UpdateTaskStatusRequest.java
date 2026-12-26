package tn.essat.projectflow.dto.task;

import jakarta.validation.constraints.NotNull;
import tn.essat.projectflow.entity.TaskStatus;

public record UpdateTaskStatusRequest(@NotNull(message = "Le statut est obligatoire") TaskStatus status) {
}
