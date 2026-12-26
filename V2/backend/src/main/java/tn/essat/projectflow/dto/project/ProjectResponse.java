package tn.essat.projectflow.dto.project;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import tn.essat.projectflow.dto.user.UserSummary;
import tn.essat.projectflow.entity.ProjectStatus;

public record ProjectResponse(
        Long id,
        String name,
        String description,
        LocalDate startDate,
        LocalDate deadline,
        ProjectStatus status,
        UserSummary owner,
        List<MemberResponse> members,
        long taskCount,
        long completedTaskCount,
        int progress,
        boolean overdue,
        LocalDateTime createdAt) {
}
