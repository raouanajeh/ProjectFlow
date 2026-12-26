package tn.essat.projectflow.service;

import tn.essat.projectflow.entity.Activity;
import tn.essat.projectflow.entity.ActivityType;
import tn.essat.projectflow.entity.Project;
import tn.essat.projectflow.entity.User;
import tn.essat.projectflow.repository.ActivityRepository;

/**
 * Enregistre les activités de la plateforme.
 */
public class ActivityLogger {

    private final ActivityRepository activityRepository;

    public ActivityLogger(ActivityRepository activityRepository) {
        this.activityRepository = activityRepository;
    }

    public void log(ActivityType type, String description, User actor, Project project) {
        Activity activity = new Activity();
        activity.setType(type);
        activity.setDescription(description.length() > 500 ? description.substring(0, 497) + "..." : description);
        activity.setActor(actor);
        activity.setProject(project);
        activityRepository.save(activity);
    }
}
