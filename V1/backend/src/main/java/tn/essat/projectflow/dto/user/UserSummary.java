package tn.essat.projectflow.dto.user;

import tn.essat.projectflow.entity.Role;

public record UserSummary(Long id, String fullName, String email, Role role, String jobTitle) {
}
