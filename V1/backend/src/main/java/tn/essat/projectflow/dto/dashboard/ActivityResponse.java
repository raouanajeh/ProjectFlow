package tn.essat.projectflow.dto.dashboard;

import java.time.LocalDateTime;
import tn.essat.projectflow.entity.ActivityType;

public record ActivityResponse(
        Long id,
        ActivityType type,
        String description,
        String actorName,
        Long projectId,
        String projectName,
        LocalDateTime createdAt) {
}
