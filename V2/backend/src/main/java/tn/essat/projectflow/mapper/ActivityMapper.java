package tn.essat.projectflow.mapper;

import org.springframework.stereotype.Component;
import tn.essat.projectflow.dto.dashboard.ActivityResponse;
import tn.essat.projectflow.entity.Activity;
import tn.essat.projectflow.entity.Project;

/** Conversion des activités en DTO. */
@Component
public class ActivityMapper {

    private static final String SYSTEM_ACTOR = "Système";

    public ActivityResponse toResponse(Activity activity) {
        Project project = activity.getProject();
        String actorName = activity.getActor() == null ? SYSTEM_ACTOR : activity.getActor().getFullName();
        return new ActivityResponse(activity.getId(), activity.getType(), activity.getDescription(), actorName,
                project == null ? null : project.getId(), project == null ? null : project.getName(),
                activity.getCreatedAt());
    }
}
