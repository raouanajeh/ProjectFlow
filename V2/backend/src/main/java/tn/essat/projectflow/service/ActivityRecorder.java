package tn.essat.projectflow.service;

import tn.essat.projectflow.entity.ActivityType;
import tn.essat.projectflow.entity.Project;
import tn.essat.projectflow.entity.User;

/** Abstraction du journal des activités (injectée au lieu d'être instanciée avec new). */
public interface ActivityRecorder {

    void record(ActivityType type, String description, User actor, Project project);
}
