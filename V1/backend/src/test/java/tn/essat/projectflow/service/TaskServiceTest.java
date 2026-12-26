package tn.essat.projectflow.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tn.essat.projectflow.dto.task.TaskResponse;
import tn.essat.projectflow.entity.Notification;
import tn.essat.projectflow.entity.Project;
import tn.essat.projectflow.entity.ProjectMember;
import tn.essat.projectflow.entity.ProjectStatus;
import tn.essat.projectflow.entity.Role;
import tn.essat.projectflow.entity.Task;
import tn.essat.projectflow.entity.TaskPriority;
import tn.essat.projectflow.entity.TaskStatus;
import tn.essat.projectflow.entity.User;
import tn.essat.projectflow.exception.BusinessRuleException;
import tn.essat.projectflow.exception.ForbiddenOperationException;
import tn.essat.projectflow.repository.ActivityRepository;
import tn.essat.projectflow.repository.NotificationRepository;
import tn.essat.projectflow.repository.ProjectRepository;
import tn.essat.projectflow.repository.TaskRepository;
import tn.essat.projectflow.repository.UserRepository;
import tn.essat.projectflow.security.CurrentUserService;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    @Mock
    private TaskRepository taskRepository;
    @Mock
    private ProjectRepository projectRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private NotificationRepository notificationRepository;
    @Mock
    private ActivityRepository activityRepository;
    @Mock
    private CurrentUserService currentUserService;

    private TaskService taskService;
    private User manager;
    private User member;
    private User outsider;
    private Project project;
    private Task task;

    @BeforeEach
    void setUp() {
        taskService = new TaskService(taskRepository, projectRepository, userRepository, notificationRepository,
                activityRepository, currentUserService);
        manager = user(1L, Role.PROJECT_MANAGER);
        member = user(2L, Role.TEAM_MEMBER);
        outsider = user(3L, Role.TEAM_MEMBER);
        project = new Project();
        project.setId(10L);
        project.setName("Projet");
        project.setOwner(manager);
        project.setStatus(ProjectStatus.ACTIVE);
        project.setStartDate(LocalDate.now());
        project.setDeadline(LocalDate.now().plusDays(30));
        project.addMember(new ProjectMember(project, member));
        task = new Task();
        task.setId(100L);
        task.setTitle("Tâche");
        task.setProject(project);
        task.setCreatedBy(manager);
        task.setAssignee(member);
    }

    private static User user(Long id, Role role) {
        User user = new User();
        user.setId(id);
        user.setFirstName("U");
        user.setLastName(String.valueOf(id));
        user.setEmail(id + "@test.tn");
        user.setRole(role);
        return user;
    }

    @Test
    void assigneeCanStartTask() {
        when(taskRepository.findById(100L)).thenReturn(Optional.of(task));
        when(currentUserService.getCurrentUser()).thenReturn(member);

        TaskResponse response = taskService.changeStatus(100L, TaskStatus.IN_PROGRESS);

        assertThat(response.status()).isEqualTo(TaskStatus.IN_PROGRESS);
        verify(notificationRepository).save(any(Notification.class));
    }

    @Test
    void assigneeCannotValidateTask() {
        when(taskRepository.findById(100L)).thenReturn(Optional.of(task));
        when(currentUserService.getCurrentUser()).thenReturn(member);

        assertThatThrownBy(() -> taskService.changeStatus(100L, TaskStatus.DONE))
                .isInstanceOf(ForbiddenOperationException.class);
        assertThat(task.getStatus()).isEqualTo(TaskStatus.TODO);
    }

    @Test
    void managerValidatesTaskAndSetsCompletionDate() {
        when(taskRepository.findById(100L)).thenReturn(Optional.of(task));
        when(currentUserService.getCurrentUser()).thenReturn(manager);

        TaskResponse response = taskService.changeStatus(100L, TaskStatus.DONE);

        assertThat(response.completedAt()).isNotNull();
        verify(notificationRepository, never()).save(any());
    }

    @Test
    void outsiderCannotChangeStatus() {
        when(taskRepository.findById(100L)).thenReturn(Optional.of(task));
        when(currentUserService.getCurrentUser()).thenReturn(outsider);

        assertThatThrownBy(() -> taskService.changeStatus(100L, TaskStatus.REVIEW))
                .isInstanceOf(ForbiddenOperationException.class);
    }

    @Test
    void cannotAssignTaskToUserOutsideProject() {
        when(taskRepository.findById(100L)).thenReturn(Optional.of(task));
        when(currentUserService.getCurrentUser()).thenReturn(manager);
        when(userRepository.findById(3L)).thenReturn(Optional.of(outsider));

        assertThatThrownBy(() -> taskService.assignTask(100L, 3L)).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void createTaskRejectsDueDateAfterProjectDeadline() {
        when(currentUserService.getCurrentUser()).thenReturn(manager);
        when(projectRepository.findById(10L)).thenReturn(Optional.of(project));

        assertThatThrownBy(() -> taskService.createTask("T", null, TaskPriority.LOW, null,
                LocalDate.now().plusDays(60), 10L, null)).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void createTaskAppliesDefaultsAndNotifiesAssignee() {
        when(currentUserService.getCurrentUser()).thenReturn(manager);
        when(projectRepository.findById(10L)).thenReturn(Optional.of(project));
        when(userRepository.findById(2L)).thenReturn(Optional.of(member));
        when(taskRepository.save(any(Task.class))).thenAnswer(invocation -> {
            Task saved = invocation.getArgument(0);
            saved.setId(200L);
            return saved;
        });

        TaskResponse response = taskService.createTask("Nouvelle", "desc", null, null, null, 10L, 2L);

        assertThat(response.priority()).isEqualTo(TaskPriority.MEDIUM);
        assertThat(response.status()).isEqualTo(TaskStatus.TODO);
        assertThat(response.assignee().id()).isEqualTo(2L);
        verify(notificationRepository).save(any(Notification.class));
    }
}
