package tn.essat.projectflow.dto.task;

/** Affectation d'une tâche ; assigneeId null pour retirer l'affectation. */
public record AssignTaskRequest(Long assigneeId) {
}
