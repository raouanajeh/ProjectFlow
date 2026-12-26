package tn.essat.projectflow.mapper;

import java.time.Clock;
import java.time.LocalDate;
import org.springframework.stereotype.Component;
import tn.essat.projectflow.dto.task.TaskResponse;
import tn.essat.projectflow.entity.Task;

/** Conversion des tâches en DTO (unique endroit, au lieu de trois copies en v1). */
@Component
public class TaskMapper {

    private final UserMapper userMapper;
    private final Clock clock;

    public TaskMapper(UserMapper userMapper, Clock clock) {
        this.userMapper = userMapper;
        this.clock = clock;
    }

    public TaskResponse toResponse(Task task) {
        return new TaskResponse(task.getId(), task.getTitle(), task.getDescription(), task.getStatus(),
                task.getPriority(), task.getDueDate(), task.getProject().getId(), task.getProject().getName(),
                userMapper.toSummary(task.getAssignee()), userMapper.toSummary(task.getCreatedBy()),
                task.isOverdue(LocalDate.now(clock)), task.getCreatedAt(), task.getUpdatedAt(),
                task.getCompletedAt());
    }
}
