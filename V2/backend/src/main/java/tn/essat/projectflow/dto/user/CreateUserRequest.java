package tn.essat.projectflow.dto.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import tn.essat.projectflow.entity.Role;
import tn.essat.projectflow.validation.StrongPassword;

public record CreateUserRequest(
        @NotBlank(message = "Le prénom est obligatoire") @Size(max = 60) String firstName,
        @NotBlank(message = "Le nom est obligatoire") @Size(max = 60) String lastName,
        @NotBlank(message = "L'email est obligatoire") @Email(message = "Email invalide") @Size(max = 120) String email,
        @StrongPassword String password,
        @NotNull(message = "Le rôle est obligatoire") Role role,
        @Size(max = 80) String jobTitle) {

    public NewAccount toNewAccount() {
        return new NewAccount(firstName, lastName, email, password, jobTitle, role);
    }
}
