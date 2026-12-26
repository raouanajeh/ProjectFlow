package tn.essat.projectflow.service;

import org.springframework.stereotype.Component;
import tn.essat.projectflow.entity.ActivityType;
import tn.essat.projectflow.entity.NotificationType;
import tn.essat.projectflow.entity.Project;
import tn.essat.projectflow.entity.User;

/** Effets de bord des opérations sur les projets : journal d'activité et notifications. */
@Component
public class ProjectEventPublisher {

    private final NotificationPublisher notifications;
    private final ActivityRecorder activities;

    public ProjectEventPublisher(NotificationPublisher notifications, ActivityRecorder activities) {
        this.notifications = notifications;
        this.activities = activities;
    }

    public void created(Project project, User actor) {
        activities.record(ActivityType.PROJECT_CREATED, describe(actor, "a créé", project), actor, project);
    }

    public void updated(Project project, User actor) {
        activities.record(ActivityType.PROJECT_UPDATED, describe(actor, "a modifié", project), actor, project);
    }

    public void archived(Project project, User actor) {
        activities.record(ActivityType.PROJECT_ARCHIVED, describe(actor, "a archivé", project), actor, project);
    }

    /** Le projet n'existe plus : l'activité n'y est pas rattachée. */
    public void deleted(String projectName, User actor) {
        activities.record(ActivityType.PROJECT_DELETED,
                actor.getFullName() + " a supprimé le projet « " + projectName + " »", actor, null);
    }

    public void memberAdded(Project project, User member, User actor) {
        notifications.publish(member, NotificationType.PROJECT_MEMBER_ADDED,
                actor.getFullName() + " vous a ajouté au projet « " + project.getName() + " »", null);
        activities.record(ActivityType.MEMBER_ADDED, actor.getFullName() + " a ajouté " + member.getFullName()
                + " au projet « " + project.getName() + " »", actor, project);
    }

    public void memberRemoved(Project project, User member, User actor) {
        activities.record(ActivityType.MEMBER_REMOVED, actor.getFullName() + " a retiré " + member.getFullName()
                + " du projet « " + project.getName() + " »", actor, project);
    }

    private static String describe(User actor, String verb, Project project) {
        return actor.getFullName() + " " + verb + " le projet « " + project.getName() + " »";
    }
}
