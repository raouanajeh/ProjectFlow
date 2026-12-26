package tn.essat.projectflow.dto.task;

import java.time.LocalDate;
import java.time.LocalDateTime;
import tn.essat.projectflow.dto.user.UserSummary;
import tn.essat.projectflow.entity.TaskPriority;
import tn.essat.projectflow.entity.TaskStatus;

public record TaskResponse(
        Long id,
        String title,
        String description,
        TaskStatus status,
        TaskPriority priority,
        LocalDate dueDate,
        Long projectId,
        String projectName,
        UserSummary assignee,
        UserSummary createdBy,
        boolean overdue,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        LocalDateTime completedAt) {
}
