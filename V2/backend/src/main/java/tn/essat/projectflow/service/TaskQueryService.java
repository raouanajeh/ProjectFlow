package tn.essat.projectflow.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.essat.projectflow.dto.task.TaskFilter;
import tn.essat.projectflow.dto.task.TaskResponse;
import tn.essat.projectflow.entity.Project;
import tn.essat.projectflow.entity.Task;
import tn.essat.projectflow.exception.ResourceNotFoundException;
import tn.essat.projectflow.mapper.TaskMapper;
import tn.essat.projectflow.repository.TaskRepository;
import tn.essat.projectflow.repository.spec.TaskSpecifications;
import tn.essat.projectflow.security.ProjectAccessPolicy;

/** Consultation et recherche des tâches (lecture seule). */
@Service
@Transactional(readOnly = true)
public class TaskQueryService {

    /** Les plus prioritaires d'abord, puis par échéance (les tâches sans échéance en dernier). */
    static final Comparator<Task> DISPLAY_ORDER =
            Comparator.comparingInt((Task task) -> task.getPriority().weight()).reversed()
                    .thenComparing(Task::getDueDate, Comparator.nullsLast(Comparator.naturalOrder()));

    private final TaskRepository taskRepository;
    private final ProjectAccessPolicy accessPolicy;
    private final TaskMapper taskMapper;
    private final Clock clock;

    public TaskQueryService(TaskRepository taskRepository, ProjectAccessPolicy accessPolicy, TaskMapper taskMapper,
                            Clock clock) {
        this.taskRepository = taskRepository;
        this.accessPolicy = accessPolicy;
        this.taskMapper = taskMapper;
        this.clock = clock;
    }

    public List<TaskResponse> search(TaskFilter filter) {
        List<Long> projectIds = accessPolicy.visibleProjects(accessPolicy.currentUser()).stream()
                .map(Project::getId)
                .toList();
        if (projectIds.isEmpty()) {
            return List.of();
        }
        return taskRepository.findAll(TaskSpecifications.matching(filter, projectIds, LocalDate.now(clock)))
                .stream()
                .sorted(DISPLAY_ORDER)
                .map(taskMapper::toResponse)
                .toList();
    }

    public TaskResponse getTask(Long id) {
        Task task = taskRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Tâche", id));
        accessPolicy.requireView(accessPolicy.currentUser(), task.getProject(), "Vous n'avez pas accès à cette tâche");
        return taskMapper.toResponse(task);
    }
}
