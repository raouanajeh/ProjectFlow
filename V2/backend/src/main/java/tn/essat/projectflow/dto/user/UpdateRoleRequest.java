package tn.essat.projectflow.dto.user;

import jakarta.validation.constraints.NotNull;
import tn.essat.projectflow.entity.Role;

public record UpdateRoleRequest(@NotNull(message = "Le rôle est obligatoire") Role role) {
}
