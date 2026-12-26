package tn.essat.projectflow.integration;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.LocalDate;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tn.essat.projectflow.entity.Role;
import tn.essat.projectflow.entity.User;
import tn.essat.projectflow.support.IntegrationTestSupport;

@DisplayName("Tableau de bord et notifications")
class DashboardAndNotificationIntegrationTest extends IntegrationTestSupport {

    @Test
    void dashboardAggregatesVisibleProjects() throws Exception {
        User manager = createUser("pm@test.tn", Role.PROJECT_MANAGER);
        User member = createUser("dev@test.tn", Role.TEAM_MEMBER);
        long projectId = createProject(manager, "Tableau");
        addMember(manager, projectId, member);
        long done = createTask(manager, projectId, "Fini", "HIGH", null, member.getId());
        createTask(manager, projectId, "Bientôt", "URGENT", LocalDate.now().plusDays(2), member.getId());
        createTask(manager, projectId, "Plus tard", "LOW", LocalDate.now().plusDays(20), null);
        doPatch("/api/tasks/" + done + "/status", manager, Map.of("status", "DONE"));

        doGet("/api/dashboard", manager)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalProjects").value(1))
                .andExpect(jsonPath("$.activeProjects").value(1))
                .andExpect(jsonPath("$.totalTasks").value(3))
                .andExpect(jsonPath("$.completedTasks").value(1))
                .andExpect(jsonPath("$.globalProgress").value(33))
                .andExpect(jsonPath("$.tasksByStatus.DONE").value(1))
                .andExpect(jsonPath("$.tasksByStatus.TODO").value(2))
                .andExpect(jsonPath("$.tasksByPriority.URGENT").value(1))
                .andExpect(jsonPath("$.upcomingDeadlines.length()").value(1))
                .andExpect(jsonPath("$.upcomingDeadlines[0].title").value("Bientôt"));

        doGet("/api/dashboard", member).andExpect(jsonPath("$.myOpenTasks").value(1));
        JsonNode activities = json(doGet("/api/dashboard", manager)).get("recentActivities");
        org.assertj.core.api.Assertions.assertThat(activities.size()).isGreaterThan(0);
    }

    @Test
    void dashboardIsEmptyForNewUser() throws Exception {
        User member = createUser("new@test.tn", Role.TEAM_MEMBER);
        doGet("/api/dashboard", member)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalProjects").value(0))
                .andExpect(jsonPath("$.globalProgress").value(0))
                .andExpect(jsonPath("$.recentActivities.length()").value(0));
    }

    @Test
    void notificationsCanBeMarkedAsRead() throws Exception {
        User manager = createUser("pm@test.tn", Role.PROJECT_MANAGER);
        User member = createUser("dev@test.tn", Role.TEAM_MEMBER);
        long projectId = createProject(manager, "Notif");
        addMember(manager, projectId, member);
        createTask(manager, projectId, "T", "LOW", null, member.getId());

        JsonNode notifications = json(doGet("/api/notifications", member));
        long id = notifications.get(0).get("id").asLong();
        doPatch("/api/notifications/" + id + "/read", member, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.read").value(true));
        doPatch("/api/notifications/" + id + "/read", manager, null).andExpect(status().isNotFound());
        doPatch("/api/notifications/read-all", member, null).andExpect(status().isNoContent());
        doGet("/api/notifications/unread-count", member).andExpect(jsonPath("$.count").value(0));
    }
}
