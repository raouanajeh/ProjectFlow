package tn.essat.projectflow.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import tn.essat.projectflow.dto.task.TaskResponse;
import tn.essat.projectflow.entity.NotificationType;
import tn.essat.projectflow.entity.ProjectStatus;
import tn.essat.projectflow.entity.TaskStatus;
import tn.essat.projectflow.exception.BusinessRuleException;
import tn.essat.projectflow.exception.ForbiddenOperationException;
import tn.essat.projectflow.mapper.TaskMapper;
import tn.essat.projectflow.mapper.UserMapper;
import tn.essat.projectflow.repository.ProjectRepository;
import tn.essat.projectflow.repository.TaskRepository;
import tn.essat.projectflow.repository.UserRepository;
import tn.essat.projectflow.security.CurrentUserService;
import tn.essat.projectflow.security.ProjectAccessPolicy;

/** Tests unitaires du cycle de vie d'une tâche (affectation, statut), dépendances simulées par Mockito. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TaskWorkflowServiceTest {

    @Mock
    private TaskRepository taskRepository;
    @Mock
    private ProjectRepository projectRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private CurrentUserService currentUserService;
    @Mock
    private NotificationPublisher notifications;
    @Mock
    private ActivityRecorder activities;

    private TaskWorkflowService service;
    private TestFixtures fx;

    @BeforeEach
    void setUp() {
        ProjectAccessPolicy policy = new ProjectAccessPolicy(currentUserService, projectRepository);
        TaskMapper mapper = new TaskMapper(new UserMapper(), Clock.systemDefaultZone());
        service = new TaskWorkflowService(taskRepository, policy, new AssigneeResolver(userRepository),
                new TaskEventPublisher(notifications, activities), mapper);
        fx = new TestFixtures();
        when(taskRepository.findById(100L)).thenReturn(Optional.of(fx.task));
    }

    @Test
    void assigneeCanStartTaskAndManagerIsNotified() {
        when(currentUserService.getCurrentUser()).thenReturn(fx.member);

        TaskResponse response = service.changeStatus(100L, TaskStatus.IN_PROGRESS);

        assertThat(response.status()).isEqualTo(TaskStatus.IN_PROGRESS);
        verify(notifications).publish(eq(fx.manager), eq(NotificationType.TASK_STATUS_CHANGED), any(), eq(100L));
    }

    @Test
    void assigneeCannotValidateTask() {
        when(currentUserService.getCurrentUser()).thenReturn(fx.member);

        assertThatThrownBy(() -> service.changeStatus(100L, TaskStatus.DONE))
                .isInstanceOf(ForbiddenOperationException.class);
        assertThat(fx.task.getStatus()).isEqualTo(TaskStatus.TODO);
    }

    @Test
    void managerValidatesTaskWithoutNotifyingHimself() {
        when(currentUserService.getCurrentUser()).thenReturn(fx.manager);

        TaskResponse response = service.changeStatus(100L, TaskStatus.DONE);

        assertThat(response.completedAt()).isNotNull();
        verify(notifications, never()).publish(any(), any(), any(), any());
    }

    @Test
    void outsiderCannotChangeStatus() {
        when(currentUserService.getCurrentUser()).thenReturn(fx.outsider);

        assertThatThrownBy(() -> service.changeStatus(100L, TaskStatus.REVIEW))
                .isInstanceOf(ForbiddenOperationException.class);
    }

    @Test
    void archivedProjectRefusesStatusChange() {
        fx.project.setStatus(ProjectStatus.ARCHIVED);
        when(currentUserService.getCurrentUser()).thenReturn(fx.manager);

        assertThatThrownBy(() -> service.changeStatus(100L, TaskStatus.REVIEW))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void cannotAssignTaskToUserOutsideProject() {
        when(currentUserService.getCurrentUser()).thenReturn(fx.manager);
        when(userRepository.findById(3L)).thenReturn(Optional.of(fx.outsider));

        assertThatThrownBy(() -> service.assign(100L, 3L)).isInstanceOf(BusinessRuleException.class);
        verify(notifications, never()).publish(any(), any(), any(), any());
    }

    @Test
    void assigningNotifiesTheNewAssignee() {
        fx.task.setAssignee(null);
        when(currentUserService.getCurrentUser()).thenReturn(fx.manager);
        when(userRepository.findById(2L)).thenReturn(Optional.of(fx.member));

        TaskResponse response = service.assign(100L, 2L);

        assertThat(response.assignee().id()).isEqualTo(2L);
        verify(notifications).publish(eq(fx.member), eq(NotificationType.TASK_ASSIGNED), any(), eq(100L));
    }

    @Test
    void overdueFlagIsComputedFromDueDate() {
        fx.task.setDueDate(LocalDate.now().minusDays(1));
        when(currentUserService.getCurrentUser()).thenReturn(fx.manager);

        assertThat(service.changeStatus(100L, TaskStatus.TODO).overdue()).isTrue();
    }
}
