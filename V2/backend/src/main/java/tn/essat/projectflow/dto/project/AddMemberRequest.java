package tn.essat.projectflow.dto.project;

import jakarta.validation.constraints.NotNull;

public record AddMemberRequest(@NotNull(message = "L'utilisateur est obligatoire") Long userId) {
}
