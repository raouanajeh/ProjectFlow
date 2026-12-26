package tn.essat.projectflow.dto.project;

import java.time.LocalDateTime;
import tn.essat.projectflow.entity.Role;

public record MemberResponse(
        Long userId,
        String fullName,
        String email,
        Role role,
        String jobTitle,
        LocalDateTime joinedAt,
        long assignedTaskCount) {
}
