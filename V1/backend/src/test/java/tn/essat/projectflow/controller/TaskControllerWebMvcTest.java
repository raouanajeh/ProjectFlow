package tn.essat.projectflow.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tn.essat.projectflow.config.CorsProperties;
import tn.essat.projectflow.config.JwtProperties;
import tn.essat.projectflow.dto.task.TaskResponse;
import tn.essat.projectflow.dto.user.UserSummary;
import tn.essat.projectflow.entity.Role;
import tn.essat.projectflow.entity.TaskPriority;
import tn.essat.projectflow.entity.TaskStatus;
import tn.essat.projectflow.exception.ForbiddenOperationException;
import tn.essat.projectflow.repository.UserRepository;
import tn.essat.projectflow.security.AppUserDetailsService;
import tn.essat.projectflow.security.JsonSecurityHandlers;
import tn.essat.projectflow.security.JwtAuthenticationFilter;
import tn.essat.projectflow.security.JwtService;
import tn.essat.projectflow.security.SecurityConfig;
import tn.essat.projectflow.service.TaskService;

/** Test de la couche web seule (sérialisation, validation, codes HTTP, sécurité). */
@WebMvcTest(TaskController.class)
@ActiveProfiles("test")
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, JwtService.class, JsonSecurityHandlers.class,
        AppUserDetailsService.class})
@org.springframework.boot.context.properties.EnableConfigurationProperties({JwtProperties.class, CorsProperties.class})
class TaskControllerWebMvcTest {

    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private TaskService taskService;
    @MockitoBean
    private UserRepository userRepository;

    private TaskResponse sample() {
        UserSummary creator = new UserSummary(1L, "Sana Trabelsi", "sana@test.tn", Role.PROJECT_MANAGER, null);
        return new TaskResponse(5L, "Tâche", null, TaskStatus.TODO, TaskPriority.HIGH, null, 2L, "Projet",
                null, creator, false, LocalDateTime.now(), LocalDateTime.now(), null);
    }

    @Test
    void anonymousRequestIsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/tasks")).andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser
    void searchReturnsJsonList() throws Exception {
        when(taskService.searchTasks(any(), any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(List.of(sample()));
        mockMvc.perform(get("/api/tasks").param("priority", "HIGH"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Tâche"))
                .andExpect(jsonPath("$[0].priority").value("HIGH"));
    }

    @Test
    @WithMockUser
    void createValidatesBody() throws Exception {
        mockMvc.perform(post("/api/tasks").contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.title").exists())
                .andExpect(jsonPath("$.fieldErrors.projectId").exists());
    }

    @Test
    @WithMockUser
    void createReturns201() throws Exception {
        when(taskService.createTask(eq("Tâche"), any(), any(), any(), any(), eq(2L), any())).thenReturn(sample());
        mockMvc.perform(post("/api/tasks").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Tâche\",\"projectId\":2,\"priority\":\"HIGH\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(5));
    }

    @Test
    @WithMockUser
    void forbiddenOperationMapsTo403() throws Exception {
        when(taskService.changeStatus(5L, TaskStatus.DONE))
                .thenThrow(new ForbiddenOperationException("Seul le responsable du projet peut valider"));
        mockMvc.perform(patch("/api/tasks/5/status").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"DONE\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Seul le responsable du projet peut valider"));
        verify(taskService).changeStatus(5L, TaskStatus.DONE);
    }

    @Test
    @WithMockUser
    void malformedEnumIsBadRequest() throws Exception {
        mockMvc.perform(patch("/api/tasks/5/status").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"FINI\"}"))
                .andExpect(status().isBadRequest());
    }
}
