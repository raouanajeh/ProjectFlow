package tn.essat.projectflow.dto.user;

import jakarta.validation.constraints.NotNull;

public record UpdateStatusRequest(@NotNull(message = "Le statut est obligatoire") Boolean active) {
}
