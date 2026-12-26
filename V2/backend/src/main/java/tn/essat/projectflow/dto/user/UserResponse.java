package tn.essat.projectflow.dto.user;

import java.time.LocalDateTime;
import tn.essat.projectflow.entity.Role;

public record UserResponse(
        Long id,
        String firstName,
        String lastName,
        String fullName,
        String email,
        Role role,
        String jobTitle,
        boolean active,
        LocalDateTime createdAt) {
}
