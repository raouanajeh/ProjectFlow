package tn.essat.projectflow.integration;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tn.essat.projectflow.entity.Role;
import tn.essat.projectflow.entity.User;
import tn.essat.projectflow.support.IntegrationTestSupport;

@DisplayName("Gestion des projets et des membres")
class ProjectIntegrationTest extends IntegrationTestSupport {

    private User admin;
    private User manager;
    private User otherManager;
    private User member;

    @BeforeEach
    void setUp() {
        admin = createUser("admin@test.tn", Role.ADMIN);
        manager = createUser("pm@test.tn", Role.PROJECT_MANAGER);
        otherManager = createUser("pm2@test.tn", Role.PROJECT_MANAGER);
        member = createUser("dev@test.tn", Role.TEAM_MEMBER);
    }

    @Test
    void managerCreatesProject() throws Exception {
        Map<String, Object> body = Map.of("name", "Portail", "startDate", "2027-01-01", "deadline", "2027-03-01");
        doPost("/api/projects", manager, body)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Portail"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.owner.email").value("pm@test.tn"))
                .andExpect(jsonPath("$.progress").value(0));
    }

    @Test
    void teamMemberCannotCreateProject() throws Exception {
        Map<String, Object> body = Map.of("name", "X", "startDate", "2027-01-01", "deadline", "2027-03-01");
        doPost("/api/projects", member, body).andExpect(status().isForbidden());
    }

    @Test
    void deadlineBeforeStartDateIsRejected() throws Exception {
        Map<String, Object> body = Map.of("name", "X", "startDate", "2027-03-01", "deadline", "2027-01-01");
        doPost("/api/projects", manager, body).andExpect(status().isBadRequest());
    }

    @Test
    void projectIsVisibleOnlyToOwnerMembersAndAdmin() throws Exception {
        long projectId = createProject(manager, "Confidentiel");
        doGet("/api/projects/" + projectId, member).andExpect(status().isForbidden());
        doGet("/api/projects/" + projectId, otherManager).andExpect(status().isForbidden());
        doGet("/api/projects/" + projectId, admin).andExpect(status().isOk());

        addMember(manager, projectId, member);
        doGet("/api/projects/" + projectId, member)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.members.length()").value(1));
        doGet("/api/projects", member).andExpect(jsonPath("$.length()").value(1));
        doGet("/api/projects", otherManager).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void onlyOwnerManagerCanUpdate() throws Exception {
        long projectId = createProject(manager, "Initial");
        Map<String, Object> body = Map.of("name", "Renommé", "startDate", LocalDate.now().toString(),
                "deadline", LocalDate.now().plusDays(10).toString(), "status", "ON_HOLD");
        doPut("/api/projects/" + projectId, otherManager, body).andExpect(status().isForbidden());
        doPut("/api/projects/" + projectId, manager, body)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Renommé"))
                .andExpect(jsonPath("$.status").value("ON_HOLD"));
    }

    @Test
    void addMemberTwiceIsConflict() throws Exception {
        long projectId = createProject(manager, "Equipe");
        doPost("/api/projects/" + projectId + "/members", manager, Map.of("userId", member.getId()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("dev@test.tn"));
        doPost("/api/projects/" + projectId + "/members", manager, Map.of("userId", member.getId()))
                .andExpect(status().isConflict());
    }

    @Test
    void removeMemberUnassignsTheirTasks() throws Exception {
        long projectId = createProject(manager, "Equipe");
        addMember(manager, projectId, member);
        long taskId = createTask(manager, projectId, "Tâche", "HIGH", null, member.getId());
        doDelete("/api/projects/" + projectId + "/members/" + member.getId(), manager)
                .andExpect(status().isNoContent());
        doGet("/api/tasks/" + taskId, manager).andExpect(jsonPath("$.assignee").doesNotExist());
    }

    @Test
    void archiveThenSecondArchiveIsRejected() throws Exception {
        long projectId = createProject(manager, "Archive");
        doPatch("/api/projects/" + projectId + "/archive", manager, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ARCHIVED"));
        doPatch("/api/projects/" + projectId + "/archive", manager, null).andExpect(status().isBadRequest());
    }

    @Test
    void deleteProjectRemovesIt() throws Exception {
        long projectId = createProject(manager, "Temporaire");
        createTask(manager, projectId, "T1", "LOW", null, null);
        doDelete("/api/projects/" + projectId, member).andExpect(status().isForbidden());
        doDelete("/api/projects/" + projectId, manager).andExpect(status().isNoContent());
        doGet("/api/projects/" + projectId, manager).andExpect(status().isNotFound());
    }

    @Test
    void listFiltersByStatusAndSearch() throws Exception {
        createProject(manager, "Alpha mobile");
        long archived = createProject(manager, "Beta web");
        doPatch("/api/projects/" + archived + "/archive", manager, null);
        doGet("/api/projects?status=ARCHIVED", manager)
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Beta web"));
        doGet("/api/projects?search=alpha", manager)
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Alpha mobile"));
    }

    @Test
    void progressReflectsCompletedTasks() throws Exception {
        long projectId = createProject(manager, "Progression");
        long done = createTask(manager, projectId, "Fait", "LOW", null, null);
        createTask(manager, projectId, "A faire", "LOW", null, null);
        doPatch("/api/tasks/" + done + "/status", manager, Map.of("status", "DONE"));
        doGet("/api/projects/" + projectId, manager)
                .andExpect(jsonPath("$.taskCount").value(2))
                .andExpect(jsonPath("$.completedTaskCount").value(1))
                .andExpect(jsonPath("$.progress").value(50));
    }
}
