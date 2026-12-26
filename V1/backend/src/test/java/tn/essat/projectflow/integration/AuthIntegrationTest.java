package tn.essat.projectflow.integration;

import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tn.essat.projectflow.entity.Role;
import tn.essat.projectflow.entity.User;
import tn.essat.projectflow.support.IntegrationTestSupport;

@DisplayName("Authentification (inscription, connexion, jeton)")
class AuthIntegrationTest extends IntegrationTestSupport {

    @Test
    void registerCreatesTeamMemberAndReturnsToken() throws Exception {
        Map<String, Object> body = Map.of("firstName", "Lina", "lastName", "Saidi",
                "email", "lina@test.tn", "password", "Password1");
        doPost("/api/auth/register", null, body)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token", notNullValue()))
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.user.role").value("TEAM_MEMBER"))
                .andExpect(jsonPath("$.user.email").value("lina@test.tn"));
    }

    @Test
    void registerRejectsDuplicateEmail() throws Exception {
        createUser("dup@test.tn", Role.TEAM_MEMBER);
        Map<String, Object> body = Map.of("firstName", "A", "lastName", "B",
                "email", "DUP@test.tn", "password", "Password1");
        doPost("/api/auth/register", null, body).andExpect(status().isConflict());
    }

    @Test
    void registerValidatesPayload() throws Exception {
        Map<String, Object> body = Map.of("firstName", "", "lastName", "B", "email", "pas-un-email",
                "password", "court");
        doPost("/api/auth/register", null, body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.firstName", notNullValue()))
                .andExpect(jsonPath("$.fieldErrors.email", notNullValue()))
                .andExpect(jsonPath("$.fieldErrors.password", notNullValue()));
    }

    @Test
    void loginReturnsJwtForValidCredentials() throws Exception {
        createUser("manager@test.tn", Role.PROJECT_MANAGER);
        doPost("/api/auth/login", null, Map.of("email", "manager@test.tn", "password", PASSWORD))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token", notNullValue()))
                .andExpect(jsonPath("$.user.role").value("PROJECT_MANAGER"));
    }

    @Test
    void loginRejectsWrongPassword() throws Exception {
        createUser("member@test.tn", Role.TEAM_MEMBER);
        doPost("/api/auth/login", null, Map.of("email", "member@test.tn", "password", "Mauvais123"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void loginRejectsDisabledAccount() throws Exception {
        User user = createUser("off@test.tn", Role.TEAM_MEMBER);
        user.setActive(false);
        userRepository.save(user);
        doPost("/api/auth/login", null, Map.of("email", "off@test.tn", "password", PASSWORD))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void protectedEndpointRequiresToken() throws Exception {
        doGet("/api/projects", null).andExpect(status().isUnauthorized());
    }

    @Test
    void invalidTokenIsRejected() throws Exception {
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/auth/me")
                        .header("Authorization", "Bearer jeton.invalide.xyz"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void meReturnsCurrentUser() throws Exception {
        User user = createUser("me@test.tn", Role.TEAM_MEMBER);
        doGet("/api/auth/me", user)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("me@test.tn"));
    }
}
