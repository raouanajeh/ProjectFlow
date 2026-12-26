package tn.essat.projectflow.support;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.junit.jupiter.api.AfterEach;
import org.springframework.jdbc.core.JdbcTemplate;
import tn.essat.projectflow.entity.Role;
import tn.essat.projectflow.entity.User;
import tn.essat.projectflow.repository.UserRepository;
import tn.essat.projectflow.security.AuthenticatedUser;
import tn.essat.projectflow.security.JwtService;

/**
 * Base des tests d'intégration : contexte Spring complet, base H2 (ou PostgreSQL via TEST_DB_URL)
 * migrée par Flyway, appels HTTP via MockMvc avec un vrai jeton JWT.
 * Chaque requête s'exécute dans sa propre transaction (comme en production) ;
 * les tables sont vidées après chaque test.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class IntegrationTestSupport {

    public static final String PASSWORD = "Secret123";

    @Autowired
    protected MockMvc mockMvc;
    @Autowired
    protected ObjectMapper objectMapper;
    @Autowired
    protected UserRepository userRepository;
    @Autowired
    protected PasswordEncoder passwordEncoder;
    @Autowired
    protected JwtService jwtService;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @AfterEach
    void cleanDatabase() {
        for (String table : new String[] {"notifications", "activities", "tasks", "project_members", "projects", "users"}) {
            jdbcTemplate.update("DELETE FROM " + table);
        }
    }

    protected User createUser(String email, Role role) {
        User user = new User();
        user.setFirstName("Prénom");
        user.setLastName(email.substring(0, email.indexOf('@')));
        user.setEmail(email);
        user.setRole(role);
        user.setJobTitle("Testeur");
        user.setPasswordHash(passwordEncoder.encode(PASSWORD));
        return userRepository.save(user);
    }

    protected String tokenFor(User user) {
        return jwtService.generateToken(AuthenticatedUser.from(user));
    }

    protected ResultActions perform(MockHttpServletRequestBuilder builder, User user, Object body) throws Exception {
        if (user != null) {
            builder.header("Authorization", "Bearer " + tokenFor(user));
        }
        if (body != null) {
            builder.contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(body));
        }
        return mockMvc.perform(builder);
    }

    protected ResultActions doGet(String url, User user) throws Exception {
        return perform(get(url), user, null);
    }

    protected ResultActions doPost(String url, User user, Object body) throws Exception {
        return perform(post(url), user, body);
    }

    protected ResultActions doPut(String url, User user, Object body) throws Exception {
        return perform(put(url), user, body);
    }

    protected ResultActions doPatch(String url, User user, Object body) throws Exception {
        return perform(patch(url), user, body);
    }

    protected ResultActions doDelete(String url, User user) throws Exception {
        return perform(delete(url), user, null);
    }

    protected JsonNode json(ResultActions result) throws Exception {
        return objectMapper.readTree(result.andReturn().getResponse().getContentAsString());
    }

    protected long createProject(User owner, String name) throws Exception {
        Map<String, Object> body = Map.of(
                "name", name,
                "description", "Projet de test",
                "startDate", LocalDate.now().minusDays(1).toString(),
                "deadline", LocalDate.now().plusDays(30).toString());
        return json(doPost("/api/projects", owner, body)).get("id").asLong();
    }

    protected void addMember(User owner, long projectId, User member) throws Exception {
        doPost("/api/projects/" + projectId + "/members", owner, Map.of("userId", member.getId()));
    }

    protected long createTask(User owner, long projectId, String title, String priority, LocalDate dueDate,
                              Long assigneeId) throws Exception {
        java.util.Map<String, Object> body = new java.util.HashMap<>();
        body.put("title", title);
        body.put("description", "Description de " + title);
        body.put("priority", priority);
        body.put("projectId", projectId);
        body.put("dueDate", dueDate == null ? null : dueDate.toString());
        body.put("assigneeId", assigneeId);
        return json(doPost("/api/tasks", owner, body)).get("id").asLong();
    }
}
