package tn.essat.projectflow.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.essat.projectflow.config.DashboardProperties;
import tn.essat.projectflow.dto.task.TaskResponse;
import tn.essat.projectflow.entity.TaskPriority;
import tn.essat.projectflow.entity.TaskStatus;
import tn.essat.projectflow.mapper.TaskMapper;
import tn.essat.projectflow.repository.TaskRepository;

/** Indicateurs sur les tâches, calculés par des requêtes d'agrégation (COUNT / GROUP BY) en base. */
@Service
@Transactional(readOnly = true)
public class TaskStatisticsService {

    private final TaskRepository taskRepository;
    private final TaskMapper taskMapper;
    private final DashboardProperties properties;
    private final Clock clock;

    public TaskStatisticsService(TaskRepository taskRepository, TaskMapper taskMapper,
                                 DashboardProperties properties, Clock clock) {
        this.taskRepository = taskRepository;
        this.taskMapper = taskMapper;
        this.properties = properties;
        this.clock = clock;
    }

    public long countOverdue(Collection<Long> projectIds) {
        if (projectIds.isEmpty()) {
            return 0;
        }
        return taskRepository.countByProjectIdInAndStatusNotAndDueDateBefore(projectIds, TaskStatus.DONE, today());
    }

    public long countOpenAssignedTo(Collection<Long> projectIds, Long userId) {
        if (projectIds.isEmpty()) {
            return 0;
        }
        return taskRepository.countByProjectIdInAndStatusNotAndAssigneeId(projectIds, TaskStatus.DONE, userId);
    }

    public Map<TaskStatus, Long> countByStatus(Collection<Long> projectIds) {
        Map<TaskStatus, Long> result = zeroes(TaskStatus.class, TaskStatus.values());
        if (projectIds.isEmpty()) {
            return result;
        }
        taskRepository.countByStatus(projectIds).forEach(row -> result.put(row.getKey(), row.getTotal()));
        return result;
    }

    public Map<TaskPriority, Long> countByPriority(Collection<Long> projectIds) {
        Map<TaskPriority, Long> result = zeroes(TaskPriority.class, TaskPriority.values());
        if (projectIds.isEmpty()) {
            return result;
        }
        taskRepository.countByPriority(projectIds).forEach(row -> result.put(row.getKey(), row.getTotal()));
        return result;
    }

    /** Tâches non terminées dont l'échéance tombe dans l'horizon configuré (7 jours par défaut). */
    public List<TaskResponse> upcomingDeadlines(Collection<Long> projectIds) {
        if (projectIds.isEmpty()) {
            return List.of();
        }
        LocalDate today = today();
        return taskRepository.findUpcoming(projectIds, TaskStatus.DONE, today,
                        today.plusDays(properties.upcomingDays()), PageRequest.of(0, properties.upcomingLimit()))
                .stream().map(taskMapper::toResponse).toList();
    }

    private LocalDate today() {
        return LocalDate.now(clock);
    }

    private static <E extends Enum<E>> Map<E, Long> zeroes(Class<E> type, E[] values) {
        Map<E, Long> map = new EnumMap<>(type);
        for (E value : values) {
            map.put(value, 0L);
        }
        return map;
    }
}
