package tn.essat.projectflow.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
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
import tn.essat.projectflow.dto.task.TaskRequest;
import tn.essat.projectflow.dto.task.TaskResponse;
import tn.essat.projectflow.entity.ActivityType;
import tn.essat.projectflow.entity.NotificationType;
import tn.essat.projectflow.entity.ProjectStatus;
import tn.essat.projectflow.entity.Task;
import tn.essat.projectflow.entity.TaskPriority;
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

@ExtendWith(MockitoExtension.class)
class TaskCommandServiceTest {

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

    private TaskCommandService service;
    private TestFixtures fx;

    @BeforeEach
    void setUp() {
        ProjectAccessPolicy policy = new ProjectAccessPolicy(currentUserService, projectRepository);
        service = new TaskCommandService(taskRepository, policy, new AssigneeResolver(userRepository),
                new TaskEventPublisher(notifications, activities),
                new TaskMapper(new UserMapper(), Clock.systemDefaultZone()));
        fx = new TestFixtures();
    }

    private TaskRequest request(LocalDate dueDate, Long assigneeId) {
        return new TaskRequest("Nouvelle", "desc", null, null, dueDate, 10L, assigneeId);
    }

    @Test
    void createAppliesDefaultsNotifiesAndRecordsActivity() {
        when(currentUserService.getCurrentUser()).thenReturn(fx.manager);
        when(projectRepository.findById(10L)).thenReturn(Optional.of(fx.project));
        when(userRepository.findById(2L)).thenReturn(Optional.of(fx.member));
        when(taskRepository.save(any(Task.class))).thenAnswer(invocation -> {
            Task saved = invocation.getArgument(0);
            saved.setId(200L);
            return saved;
        });

        TaskResponse response = service.create(request(null, 2L));

        assertThat(response.priority()).isEqualTo(TaskPriority.MEDIUM);
        assertThat(response.status()).isEqualTo(TaskStatus.TODO);
        assertThat(response.assignee().id()).isEqualTo(2L);
        verify(notifications).publish(eq(fx.member), eq(NotificationType.TASK_ASSIGNED), any(), eq(200L));
        verify(activities).record(eq(ActivityType.TASK_CREATED), any(), eq(fx.manager), eq(fx.project));
    }

    @Test
    void createRejectsDueDateAfterProjectDeadline() {
        when(currentUserService.getCurrentUser()).thenReturn(fx.manager);
        when(projectRepository.findById(10L)).thenReturn(Optional.of(fx.project));

        assertThatThrownBy(() -> service.create(request(LocalDate.now().plusDays(60), null)))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void createRefusedForMembersAndForArchivedProject() {
        when(projectRepository.findById(10L)).thenReturn(Optional.of(fx.project));
        when(currentUserService.getCurrentUser()).thenReturn(fx.member);
        assertThatThrownBy(() -> service.create(request(null, null))).isInstanceOf(ForbiddenOperationException.class);

        fx.project.setStatus(ProjectStatus.ARCHIVED);
        when(currentUserService.getCurrentUser()).thenReturn(fx.admin);
        assertThatThrownBy(() -> service.create(request(null, null))).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void updateKeepsUnchangedAssigneeAndMarksCompletion() {
        when(taskRepository.findById(100L)).thenReturn(Optional.of(fx.task));
        when(currentUserService.getCurrentUser()).thenReturn(fx.manager);

        TaskResponse response = service.update(100L,
                new TaskRequest("Titre", null, TaskPriority.URGENT, TaskStatus.DONE, null, 10L, 2L));

        assertThat(response.priority()).isEqualTo(TaskPriority.URGENT);
        assertThat(response.completedAt()).isNotNull();
        assertThat(response.assignee().id()).isEqualTo(2L);
    }
}
