package tn.essat.projectflow.service.impl;

import org.springframework.stereotype.Component;
import tn.essat.projectflow.common.TextUtils;
import tn.essat.projectflow.entity.Activity;
import tn.essat.projectflow.entity.ActivityType;
import tn.essat.projectflow.entity.Project;
import tn.essat.projectflow.entity.User;
import tn.essat.projectflow.repository.ActivityRepository;
import tn.essat.projectflow.service.ActivityRecorder;

/** Implémentation du journal des activités persistée en base. */
@Component
public class DatabaseActivityRecorder implements ActivityRecorder {

    private final ActivityRepository activityRepository;

    public DatabaseActivityRecorder(ActivityRepository activityRepository) {
        this.activityRepository = activityRepository;
    }

    @Override
    public void record(ActivityType type, String description, User actor, Project project) {
        Activity activity = new Activity();
        activity.setType(type);
        activity.setDescription(TextUtils.abbreviate(description, Activity.DESCRIPTION_MAX_LENGTH));
        activity.setActor(actor);
        activity.setProject(project);
        activityRepository.save(activity);
    }
}
