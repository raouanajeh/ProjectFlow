package tn.essat.projectflow.dto.task;

import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import tn.essat.projectflow.entity.TaskPriority;
import tn.essat.projectflow.entity.TaskStatus;

/**
 * Objet paramètre de la recherche de tâches (remplace la liste de 8 paramètres de la v1).
 * Lié directement aux paramètres de requête GET /api/tasks.
 */
public record TaskFilter(
        String search,
        TaskStatus status,
        TaskPriority priority,
        Long projectId,
        Long assigneeId,
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dueFrom,
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dueTo,
        Boolean overdue) {

    public static TaskFilter empty() {
        return new TaskFilter(null, null, null, null, null, null, null, null);
    }

    public boolean hasSearch() {
        return search != null && !search.isBlank();
    }

    public boolean onlyOverdue() {
        return Boolean.TRUE.equals(overdue);
    }
}
