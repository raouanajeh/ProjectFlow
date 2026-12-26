package tn.essat.projectflow.dto.user;

import jakarta.validation.constraints.NotBlank;
import tn.essat.projectflow.validation.StrongPassword;

public record ChangePasswordRequest(
        @NotBlank(message = "Le mot de passe actuel est obligatoire") String currentPassword,
        @StrongPassword String newPassword) {
}
