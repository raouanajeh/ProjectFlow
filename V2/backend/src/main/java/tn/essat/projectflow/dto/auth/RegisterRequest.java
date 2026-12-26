package tn.essat.projectflow.dto.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import tn.essat.projectflow.dto.user.NewAccount;
import tn.essat.projectflow.entity.Role;
import tn.essat.projectflow.validation.StrongPassword;

public record RegisterRequest(
        @NotBlank(message = "Le prénom est obligatoire") @Size(max = 60) String firstName,
        @NotBlank(message = "Le nom est obligatoire") @Size(max = 60) String lastName,
        @NotBlank(message = "L'email est obligatoire") @Email(message = "Email invalide") @Size(max = 120) String email,
        @StrongPassword String password,
        @Size(max = 80) String jobTitle) {

    /** Une inscription publique crée toujours un compte TEAM_MEMBER. */
    public NewAccount toNewAccount() {
        return new NewAccount(firstName, lastName, email, password, jobTitle, Role.TEAM_MEMBER);
    }
}
