package tn.essat.projectflow.integration;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tn.essat.projectflow.entity.Role;
import tn.essat.projectflow.entity.User;
import tn.essat.projectflow.support.IntegrationTestSupport;

@DisplayName("Gestion des utilisateurs, rôles et profil")
class UserAdminIntegrationTest extends IntegrationTestSupport {

    private User admin;
    private User manager;
    private User member;

    @BeforeEach
    void setUp() {
        admin = createUser("admin@test.tn", Role.ADMIN);
        manager = createUser("pm@test.tn", Role.PROJECT_MANAGER);
        member = createUser("dev@test.tn", Role.TEAM_MEMBER);
    }

    @Test
    void adminCreatesUserWithRole() throws Exception {
        Map<String, Object> body = Map.of("firstName", "Nour", "lastName", "Ali", "email", "nour@test.tn",
                "password", "Password1", "role", "PROJECT_MANAGER");
        doPost("/api/users", admin, body)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("PROJECT_MANAGER"));
    }

    @Test
    void managerCannotCreateUser() throws Exception {
        Map<String, Object> body = Map.of("firstName", "Nour", "lastName", "Ali", "email", "nour@test.tn",
                "password", "Password1", "role", "ADMIN");
        doPost("/api/users", manager, body).andExpect(status().isForbidden());
    }

    @Test
    void adminChangesRole() throws Exception {
        doPatch("/api/users/" + member.getId() + "/role", admin, Map.of("role", "PROJECT_MANAGER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("PROJECT_MANAGER"));
    }

    @Test
    void adminCannotChangeOwnRole() throws Exception {
        doPatch("/api/users/" + admin.getId() + "/role", admin, Map.of("role", "TEAM_MEMBER"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void memberCannotChangeRoles() throws Exception {
        doPatch("/api/users/" + manager.getId() + "/role", member, Map.of("role", "TEAM_MEMBER"))
                .andExpect(status().isForbidden());
    }

    @Test
    void deactivatedUserCannotLogin() throws Exception {
        doPatch("/api/users/" + member.getId() + "/status", admin, Map.of("active", false))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));
        doPost("/api/auth/login", null, Map.of("email", "dev@test.tn", "password", PASSWORD))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void listUsersSupportsSearch() throws Exception {
        doGet("/api/users?search=pm@", member)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].email").value("pm@test.tn"));
    }

    @Test
    void userUpdatesOwnProfile() throws Exception {
        doPut("/api/users/me", member, Map.of("firstName", "Mehdi", "lastName", "Jlassi", "jobTitle", "Dev"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Mehdi Jlassi"));
    }

    @Test
    void changePasswordRequiresCurrentPassword() throws Exception {
        doPut("/api/users/me/password", member, Map.of("currentPassword", "Faux1234", "newPassword", "Nouveau123"))
                .andExpect(status().isBadRequest());
        doPut("/api/users/me/password", member, Map.of("currentPassword", PASSWORD, "newPassword", "Nouveau123"))
                .andExpect(status().isNoContent());
        doPost("/api/auth/login", null, Map.of("email", "dev@test.tn", "password", "Nouveau123"))
                .andExpect(status().isOk());
    }

    @Test
    void unknownUserReturns404() throws Exception {
        doGet("/api/users/999999", admin).andExpect(status().isNotFound());
    }
}
