package tn.essat.projectflow.service;

import org.springframework.stereotype.Component;
import tn.essat.projectflow.entity.ActivityType;
import tn.essat.projectflow.entity.NotificationType;
import tn.essat.projectflow.entity.Task;
import tn.essat.projectflow.entity.TaskStatus;
import tn.essat.projectflow.entity.User;

/**
 * Effets de bord des opérations sur les tâches : journal d'activité et notifications.
 * Les services de commande restent centrés sur les règles métier.
 */
@Component
public class TaskEventPublisher {

    private final NotificationPublisher notifications;
    private final ActivityRecorder activities;

    public TaskEventPublisher(NotificationPublisher notifications, ActivityRecorder activities) {
        this.notifications = notifications;
        this.activities = activities;
    }

    public void created(Task task, User actor) {
        record(ActivityType.TASK_CREATED, actor.getFullName() + " a créé la tâche « " + task.getTitle() + " »",
                task, actor);
    }

    public void updated(Task task, User actor) {
        record(ActivityType.TASK_UPDATED, actor.getFullName() + " a modifié la tâche « " + task.getTitle() + " »",
                task, actor);
    }

    public void deleted(Task task, User actor) {
        record(ActivityType.TASK_DELETED, actor.getFullName() + " a supprimé la tâche « " + task.getTitle() + " »",
                task, actor);
    }

    public void assigned(Task task, User actor) {
        notifyAssignee(task, actor);
        record(ActivityType.TASK_ASSIGNED, actor.getFullName() + " a affecté « " + task.getTitle() + " » à "
                + task.getAssignee().getFullName(), task, actor);
    }

    public void unassigned(Task task, User actor) {
        record(ActivityType.TASK_ASSIGNED,
                actor.getFullName() + " a retiré l'affectation de « " + task.getTitle() + " »", task, actor);
    }

    /** Notifie le nouvel affecté, sauf s'il s'est affecté lui-même la tâche. */
    public void notifyAssignee(Task task, User actor) {
        User assignee = task.getAssignee();
        if (assignee == null || assignee.equals(actor)) {
            return;
        }
        notifications.publish(assignee, NotificationType.TASK_ASSIGNED, actor.getFullName()
                + " vous a affecté la tâche « " + task.getTitle() + " » (projet " + task.getProject().getName() + ")",
                task.getId());
    }

    /** Prévient le responsable quand un membre fait avancer sa tâche. */
    public void statusChanged(Task task, TaskStatus previous, User actor, boolean changedByManager) {
        User owner = task.getProject().getOwner();
        if (!changedByManager && !owner.equals(actor)) {
            notifications.publish(owner, NotificationType.TASK_STATUS_CHANGED, actor.getFullName() + " a passé « "
                    + task.getTitle() + " » de " + previous + " à " + task.getStatus(), task.getId());
        }
        record(ActivityType.TASK_STATUS_CHANGED,
                actor.getFullName() + " a passé « " + task.getTitle() + " » à " + task.getStatus(), task, actor);
    }

    private void record(ActivityType type, String description, Task task, User actor) {
        activities.record(type, description, actor, task.getProject());
    }
}
