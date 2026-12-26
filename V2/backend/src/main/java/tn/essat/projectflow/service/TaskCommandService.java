package tn.essat.projectflow.service;

import java.time.LocalDate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.essat.projectflow.dto.task.TaskRequest;
import tn.essat.projectflow.dto.task.TaskResponse;
import tn.essat.projectflow.entity.Project;
import tn.essat.projectflow.entity.Task;
import tn.essat.projectflow.entity.TaskPriority;
import tn.essat.projectflow.entity.TaskStatus;
import tn.essat.projectflow.entity.User;
import tn.essat.projectflow.exception.BusinessRuleException;
import tn.essat.projectflow.exception.ResourceNotFoundException;
import tn.essat.projectflow.mapper.TaskMapper;
import tn.essat.projectflow.repository.TaskRepository;
import tn.essat.projectflow.security.ProjectAccessPolicy;

/** Création, modification et suppression des tâches. */
@Service
@Transactional
public class TaskCommandService {

    private final TaskRepository taskRepository;
    private final ProjectAccessPolicy accessPolicy;
    private final AssigneeResolver assigneeResolver;
    private final TaskEventPublisher events;
    private final TaskMapper taskMapper;

    public TaskCommandService(TaskRepository taskRepository, ProjectAccessPolicy accessPolicy,
                              AssigneeResolver assigneeResolver, TaskEventPublisher events, TaskMapper taskMapper) {
        this.taskRepository = taskRepository;
        this.accessPolicy = accessPolicy;
        this.assigneeResolver = assigneeResolver;
        this.events = events;
        this.taskMapper = taskMapper;
    }

    public TaskResponse create(TaskRequest request) {
        Project project = accessPolicy.loadManageable(request.projectId(),
                "Vous ne pouvez pas créer de tâche dans ce projet");
        requireNotArchived(project);
        requireDueDateWithinProject(project, request.dueDate());
        User actor = accessPolicy.currentUser();

        Task task = new Task();
        task.setProject(project);
        task.setCreatedBy(actor);
        task.setTitle(request.title().trim());
        task.setDescription(request.description());
        task.setDueDate(request.dueDate());
        task.setPriority(request.priority() == null ? TaskPriority.MEDIUM : request.priority());
        task.changeStatus(request.status() == null ? TaskStatus.TODO : request.status());
        task.setAssignee(assigneeResolver.resolve(project, request.assigneeId()));

        Task saved = taskRepository.save(task);
        project.getTasks().add(saved);
        events.notifyAssignee(saved, actor);
        events.created(saved, actor);
        return taskMapper.toResponse(saved);
    }

    public TaskResponse update(Long id, TaskRequest request) {
        Task task = findTask(id);
        Project project = task.getProject();
        User actor = accessPolicy.currentUser();
        accessPolicy.requireManage(actor, project, "Vous ne pouvez pas modifier cette tâche");
        requireDueDateWithinProject(project, request.dueDate());

        task.setTitle(request.title().trim());
        task.setDescription(request.description());
        task.setDueDate(request.dueDate());
        if (request.priority() != null) {
            task.setPriority(request.priority());
        }
        if (request.status() != null && request.status() != task.getStatus()) {
            task.changeStatus(request.status());
        }
        reassign(task, request.assigneeId(), actor);
        events.updated(task, actor);
        return taskMapper.toResponse(task);
    }

    public void delete(Long id) {
        Task task = findTask(id);
        User actor = accessPolicy.currentUser();
        accessPolicy.requireManage(actor, task.getProject(), "Vous ne pouvez pas supprimer cette tâche");
        task.getProject().getTasks().remove(task);
        taskRepository.delete(task);
        events.deleted(task, actor);
    }

    /** Change l'affecté seulement s'il est différent ; le nouvel affecté est notifié. */
    private void reassign(Task task, Long assigneeId, User actor) {
        boolean unchanged = assigneeId != null && task.getAssignee() != null
                && task.getAssignee().getId().equals(assigneeId);
        if (!unchanged) {
            task.setAssignee(assigneeResolver.resolve(task.getProject(), assigneeId));
            events.notifyAssignee(task, actor);
        }
    }

    private Task findTask(Long id) {
        return taskRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Tâche", id));
    }

    private static void requireNotArchived(Project project) {
        if (project.isArchived()) {
            throw new BusinessRuleException("Impossible d'ajouter une tâche à un projet archivé");
        }
    }

    private static void requireDueDateWithinProject(Project project, LocalDate dueDate) {
        if (dueDate != null && dueDate.isAfter(project.getDeadline())) {
            throw new BusinessRuleException("L'échéance de la tâche dépasse la date limite du projet");
        }
    }
}
