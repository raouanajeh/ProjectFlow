package tn.essat.projectflow.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.essat.projectflow.dto.task.TaskResponse;
import tn.essat.projectflow.entity.Task;
import tn.essat.projectflow.entity.TaskStatus;
import tn.essat.projectflow.entity.User;
import tn.essat.projectflow.exception.BusinessRuleException;
import tn.essat.projectflow.exception.ResourceNotFoundException;
import tn.essat.projectflow.mapper.TaskMapper;
import tn.essat.projectflow.repository.TaskRepository;
import tn.essat.projectflow.security.ProjectAccessPolicy;

/** Cycle de vie d'une tâche : affectation à un membre et changement de statut. */
@Service
@Transactional
public class TaskWorkflowService {

    private final TaskRepository taskRepository;
    private final ProjectAccessPolicy accessPolicy;
    private final AssigneeResolver assigneeResolver;
    private final TaskEventPublisher events;
    private final TaskMapper taskMapper;

    public TaskWorkflowService(TaskRepository taskRepository, ProjectAccessPolicy accessPolicy,
                               AssigneeResolver assigneeResolver, TaskEventPublisher events, TaskMapper taskMapper) {
        this.taskRepository = taskRepository;
        this.accessPolicy = accessPolicy;
        this.assigneeResolver = assigneeResolver;
        this.events = events;
        this.taskMapper = taskMapper;
    }

    /** Affecte la tâche à un membre du projet, ou retire l'affectation si assigneeId est null. */
    public TaskResponse assign(Long id, Long assigneeId) {
        Task task = findTask(id);
        User actor = accessPolicy.currentUser();
        accessPolicy.requireManage(actor, task.getProject(), "Vous ne pouvez pas affecter cette tâche");
        task.setAssignee(assigneeResolver.resolve(task.getProject(), assigneeId));
        if (task.getAssignee() == null) {
            events.unassigned(task, actor);
        } else {
            events.assigned(task, actor);
        }
        return taskMapper.toResponse(task);
    }

    public TaskResponse changeStatus(Long id, TaskStatus newStatus) {
        Task task = findTask(id);
        User actor = accessPolicy.currentUser();
        accessPolicy.requireStatusParticipant(actor, task);
        if (task.getProject().isArchived()) {
            throw new BusinessRuleException("Le projet est archivé");
        }
        TaskStatus previous = task.getStatus();
        if (previous == newStatus) {
            return taskMapper.toResponse(task);
        }
        accessPolicy.requireApproval(actor, task, newStatus);
        task.changeStatus(newStatus);
        events.statusChanged(task, previous, actor, accessPolicy.canManage(actor, task.getProject()));
        return taskMapper.toResponse(task);
    }

    private Task findTask(Long id) {
        return taskRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Tâche", id));
    }
}
