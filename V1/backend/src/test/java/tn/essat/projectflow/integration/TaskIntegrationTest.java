package tn.essat.projectflow.integration;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tn.essat.projectflow.entity.Role;
import tn.essat.projectflow.entity.User;
import tn.essat.projectflow.support.IntegrationTestSupport;

@DisplayName("Gestion des tâches : CRUD, affectation, statuts, recherche")
class TaskIntegrationTest extends IntegrationTestSupport {

    private User manager;
    private User member;
    private User outsider;
    private long projectId;

    @BeforeEach
    void setUp() throws Exception {
        manager = createUser("pm@test.tn", Role.PROJECT_MANAGER);
        member = createUser("dev@test.tn", Role.TEAM_MEMBER);
        outsider = createUser("other@test.tn", Role.TEAM_MEMBER);
        projectId = createProject(manager, "Projet tâches");
        addMember(manager, projectId, member);
    }

    @Test
    void managerCreatesTaskWithDefaults() throws Exception {
        Map<String, Object> body = Map.of("title", "Nouvelle tâche", "projectId", projectId);
        doPost("/api/tasks", manager, body)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("TODO"))
                .andExpect(jsonPath("$.priority").value("MEDIUM"))
                .andExpect(jsonPath("$.projectName").value("Projet tâches"))
                .andExpect(jsonPath("$.createdBy.email").value("pm@test.tn"));
    }

    @Test
    void titleIsMandatory() throws Exception {
        doPost("/api/tasks", manager, Map.of("title", " ", "projectId", projectId))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.title").exists());
    }

    @Test
    void memberCannotCreateTask() throws Exception {
        doPost("/api/tasks", member, Map.of("title", "Interdit", "projectId", projectId))
                .andExpect(status().isForbidden());
    }

    @Test
    void dueDateAfterProjectDeadlineIsRejected() throws Exception {
        Map<String, Object> body = Map.of("title", "Trop tard", "projectId", projectId,
                "dueDate", LocalDate.now().plusYears(1).toString());
        doPost("/api/tasks", manager, body).andExpect(status().isBadRequest());
    }

    @Test
    void assigningToNonMemberIsRejected() throws Exception {
        long taskId = createTask(manager, projectId, "A affecter", "HIGH", null, null);
        doPatch("/api/tasks/" + taskId + "/assignee", manager, Map.of("assigneeId", outsider.getId()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void assigningTaskNotifiesTheMember() throws Exception {
        long taskId = createTask(manager, projectId, "A affecter", "HIGH", null, null);
        doPatch("/api/tasks/" + taskId + "/assignee", manager, Map.of("assigneeId", member.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assignee.email").value("dev@test.tn"));
        doGet("/api/notifications", member)
                .andExpect(jsonPath("$[0].type").value("TASK_ASSIGNED"))
                .andExpect(jsonPath("$[0].taskId").value(taskId))
                .andExpect(jsonPath("$[0].read").value(false));
        doGet("/api/notifications/unread-count", member).andExpect(jsonPath("$.count").value(2));
    }

    @Test
    void unassignWithNullAssignee() throws Exception {
        long taskId = createTask(manager, projectId, "Retrait", "LOW", null, member.getId());
        Map<String, Object> body = new HashMap<>();
        body.put("assigneeId", null);
        doPatch("/api/tasks/" + taskId + "/assignee", manager, body)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assignee").doesNotExist());
    }

    @Test
    void assigneeMovesTaskUpToReviewButNotDone() throws Exception {
        long taskId = createTask(manager, projectId, "Workflow", "MEDIUM", null, member.getId());
        doPatch("/api/tasks/" + taskId + "/status", member, Map.of("status", "IN_PROGRESS"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));
        doPatch("/api/tasks/" + taskId + "/status", member, Map.of("status", "REVIEW"))
                .andExpect(status().isOk());
        doPatch("/api/tasks/" + taskId + "/status", member, Map.of("status", "DONE"))
                .andExpect(status().isForbidden());
        doPatch("/api/tasks/" + taskId + "/status", manager, Map.of("status", "DONE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.completedAt").exists());
    }

    @Test
    void statusChangeByMemberNotifiesManager() throws Exception {
        long taskId = createTask(manager, projectId, "Suivi", "MEDIUM", null, member.getId());
        doPatch("/api/tasks/" + taskId + "/status", member, Map.of("status", "IN_PROGRESS"));
        doGet("/api/notifications", manager).andExpect(jsonPath("$[0].type").value("TASK_STATUS_CHANGED"));
    }

    @Test
    void nonAssigneeMemberCannotChangeStatus() throws Exception {
        long taskId = createTask(manager, projectId, "Pas à moi", "MEDIUM", null, null);
        doPatch("/api/tasks/" + taskId + "/status", member, Map.of("status", "IN_PROGRESS"))
                .andExpect(status().isForbidden());
    }

    @Test
    void outsiderCannotReadTask() throws Exception {
        long taskId = createTask(manager, projectId, "Privée", "MEDIUM", null, null);
        doGet("/api/tasks/" + taskId, outsider).andExpect(status().isForbidden());
        doGet("/api/tasks", outsider).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void updateTaskChangesFieldsAndReassigns() throws Exception {
        long taskId = createTask(manager, projectId, "Avant", "LOW", null, null);
        Map<String, Object> body = new HashMap<>();
        body.put("title", "Après");
        body.put("description", "Nouvelle description");
        body.put("priority", "URGENT");
        body.put("status", "IN_PROGRESS");
        body.put("projectId", projectId);
        body.put("assigneeId", member.getId());
        body.put("dueDate", LocalDate.now().plusDays(3).toString());
        doPut("/api/tasks/" + taskId, manager, body)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Après"))
                .andExpect(jsonPath("$.priority").value("URGENT"))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.assignee.email").value("dev@test.tn"));
    }

    @Test
    void searchFiltersCombine() throws Exception {
        createTask(manager, projectId, "Maquette accueil", "HIGH", LocalDate.now().plusDays(2), member.getId());
        createTask(manager, projectId, "API utilisateurs", "URGENT", LocalDate.now().plusDays(5), null);
        createTask(manager, projectId, "Documentation", "LOW", null, null);

        doGet("/api/tasks?search=maquette", manager)
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title").value("Maquette accueil"));
        doGet("/api/tasks?priority=URGENT", manager).andExpect(jsonPath("$.length()").value(1));
        doGet("/api/tasks?assigneeId=" + member.getId(), manager).andExpect(jsonPath("$.length()").value(1));
        doGet("/api/tasks?status=TODO&projectId=" + projectId, manager).andExpect(jsonPath("$.length()").value(3));
        doGet("/api/tasks?dueFrom=" + LocalDate.now() + "&dueTo=" + LocalDate.now().plusDays(3), manager)
                .andExpect(jsonPath("$.length()").value(1));
        doGet("/api/tasks", manager).andExpect(jsonPath("$[0].priority").value("URGENT"));
    }

    @Test
    void invalidFilterValueIsBadRequest() throws Exception {
        doGet("/api/tasks?status=INCONNU", manager).andExpect(status().isBadRequest());
    }

    @Test
    void deleteTask() throws Exception {
        long taskId = createTask(manager, projectId, "A supprimer", "LOW", null, null);
        doDelete("/api/tasks/" + taskId, member).andExpect(status().isForbidden());
        doDelete("/api/tasks/" + taskId, manager).andExpect(status().isNoContent());
        doGet("/api/tasks/" + taskId, manager).andExpect(status().isNotFound());
    }

    @Test
    void archivedProjectRefusesNewTasks() throws Exception {
        doPatch("/api/projects/" + projectId + "/archive", manager, null);
        doPost("/api/tasks", manager, Map.of("title", "Trop tard", "projectId", projectId))
                .andExpect(status().isBadRequest());
    }
}
