package tn.essat.projectflow.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.essat.projectflow.dto.task.TaskResponse;
import tn.essat.projectflow.dto.user.UserSummary;
import tn.essat.projectflow.entity.ActivityType;
import tn.essat.projectflow.entity.Notification;
import tn.essat.projectflow.entity.NotificationType;
import tn.essat.projectflow.entity.Project;
import tn.essat.projectflow.entity.ProjectStatus;
import tn.essat.projectflow.entity.Role;
import tn.essat.projectflow.entity.Task;
import tn.essat.projectflow.entity.TaskPriority;
import tn.essat.projectflow.entity.TaskStatus;
import tn.essat.projectflow.entity.User;
import tn.essat.projectflow.exception.BusinessRuleException;
import tn.essat.projectflow.exception.ForbiddenOperationException;
import tn.essat.projectflow.exception.ResourceNotFoundException;
import tn.essat.projectflow.repository.ActivityRepository;
import tn.essat.projectflow.repository.NotificationRepository;
import tn.essat.projectflow.repository.ProjectRepository;
import tn.essat.projectflow.repository.TaskRepository;
import tn.essat.projectflow.repository.UserRepository;
import tn.essat.projectflow.security.CurrentUserService;

/**
 * Gestion des tâches : création, modification, recherche, affectation,
 * changement de statut, notifications et journalisation.
 */
@Service
public class TaskService {

    private final TaskRepository taskRepository;
    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final NotificationRepository notificationRepository;
    private final CurrentUserService currentUserService;
    private final ActivityLogger activityLogger;

    public TaskService(TaskRepository taskRepository, ProjectRepository projectRepository,
                       UserRepository userRepository, NotificationRepository notificationRepository,
                       ActivityRepository activityRepository, CurrentUserService currentUserService) {
        this.taskRepository = taskRepository;
        this.projectRepository = projectRepository;
        this.userRepository = userRepository;
        this.notificationRepository = notificationRepository;
        this.currentUserService = currentUserService;
        this.activityLogger = new ActivityLogger(activityRepository);
    }

    /**
     * Recherche des tâches visibles par l'utilisateur connecté avec filtres optionnels.
     */
    @Transactional(readOnly = true)
    public List<TaskResponse> searchTasks(String search, String status, String priority, Long projectId,
                                          Long assigneeId, LocalDate dueFrom, LocalDate dueTo, Boolean overdue) {
        User user = currentUserService.getCurrentUser();
        List<Project> projects;
        if (user.getRole() == Role.ADMIN) {
            projects = projectRepository.findAll();
        } else {
            projects = projectRepository.findVisibleForUser(user.getId());
        }
        List<Long> projectIds = new ArrayList<>();
        for (Project project : projects) {
            projectIds.add(project.getId());
        }
        if (projectIds.isEmpty()) {
            return List.of();
        }
        TaskStatus statusFilter = null;
        if (status != null && !status.isBlank()) {
            try {
                statusFilter = TaskStatus.valueOf(status.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ex) {
                throw new BusinessRuleException("Statut inconnu : " + status);
            }
        }
        TaskPriority priorityFilter = null;
        if (priority != null && !priority.isBlank()) {
            try {
                priorityFilter = TaskPriority.valueOf(priority.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ex) {
                throw new BusinessRuleException("Priorité inconnue : " + priority);
            }
        }
        List<Task> tasks = taskRepository.findByProjectIdIn(projectIds);
        List<Task> filtered = new ArrayList<>();
        LocalDate today = LocalDate.now();
        for (Task task : tasks) {
            if (search != null && !search.isBlank()) {
                String term = search.trim().toLowerCase(Locale.ROOT);
                if (!task.getTitle().toLowerCase(Locale.ROOT).contains(term)) {
                    if (task.getDescription() == null
                            || !task.getDescription().toLowerCase(Locale.ROOT).contains(term)) {
                        continue;
                    }
                }
            }
            if (statusFilter != null && task.getStatus() != statusFilter) {
                continue;
            }
            if (priorityFilter != null && task.getPriority() != priorityFilter) {
                continue;
            }
            if (projectId != null && !task.getProject().getId().equals(projectId)) {
                continue;
            }
            if (assigneeId != null) {
                if (task.getAssignee() == null || !task.getAssignee().getId().equals(assigneeId)) {
                    continue;
                }
            }
            if (dueFrom != null || dueTo != null) {
                if (task.getDueDate() == null) {
                    continue;
                } else {
                    if (dueFrom != null && task.getDueDate().isBefore(dueFrom)) {
                        continue;
                    }
                    if (dueTo != null && task.getDueDate().isAfter(dueTo)) {
                        continue;
                    }
                }
            }
            if (overdue != null && overdue) {
                if (task.getDueDate() == null || !task.getDueDate().isBefore(today)
                        || task.getStatus() == TaskStatus.DONE) {
                    continue;
                }
            }
            filtered.add(task);
        }
        filtered.sort(Comparator.comparingInt((Task t) -> priorityWeight(t.getPriority())).reversed()
                .thenComparing(Task::getDueDate, Comparator.nullsLast(Comparator.naturalOrder())));
        List<TaskResponse> responses = new ArrayList<>();
        for (Task task : filtered) {
            responses.add(toResponse(task));
        }
        return responses;
    }

    @Transactional(readOnly = true)
    public TaskResponse getTask(Long id) {
        Task task = findTask(id);
        User user = currentUserService.getCurrentUser();
        if (!canView(user, task.getProject())) {
            throw new ForbiddenOperationException("Vous n'avez pas accès à cette tâche");
        }
        return toResponse(task);
    }

    @Transactional
    public TaskResponse createTask(String title, String description, TaskPriority priority, TaskStatus status,
                                   LocalDate dueDate, Long projectId, Long assigneeId) {
        User user = currentUserService.getCurrentUser();
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Projet", projectId));
        if (!canManage(user, project)) {
            throw new ForbiddenOperationException("Vous ne pouvez pas créer de tâche dans ce projet");
        }
        if (project.getStatus() == ProjectStatus.ARCHIVED) {
            throw new BusinessRuleException("Impossible d'ajouter une tâche à un projet archivé");
        }
        if (dueDate != null && dueDate.isAfter(project.getDeadline())) {
            throw new BusinessRuleException("L'échéance de la tâche dépasse la date limite du projet");
        }
        Task task = new Task();
        task.setTitle(title.trim());
        task.setDescription(description);
        task.setPriority(priority == null ? TaskPriority.MEDIUM : priority);
        task.setStatus(status == null ? TaskStatus.TODO : status);
        task.setDueDate(dueDate);
        task.setProject(project);
        task.setCreatedBy(user);
        if (task.getStatus() == TaskStatus.DONE) {
            task.setCompletedAt(LocalDateTime.now());
        }
        if (assigneeId != null) {
            User assignee = userRepository.findById(assigneeId)
                    .orElseThrow(() -> new ResourceNotFoundException("Utilisateur", assigneeId));
            if (!project.hasMember(assignee) && !project.getOwner().getId().equals(assignee.getId())) {
                throw new BusinessRuleException("La tâche doit être affectée à un membre du projet");
            }
            if (!assignee.isActive()) {
                throw new BusinessRuleException("Impossible d'affecter une tâche à un compte désactivé");
            }
            task.setAssignee(assignee);
        }
        Task saved = taskRepository.save(task);
        project.getTasks().add(saved);
        if (saved.getAssignee() != null && !saved.getAssignee().getId().equals(user.getId())) {
            Notification notification = new Notification();
            notification.setRecipient(saved.getAssignee());
            notification.setType(NotificationType.TASK_ASSIGNED);
            String message = user.getFullName() + " vous a affecté la tâche « " + saved.getTitle()
                    + " » (projet " + project.getName() + ")";
            notification.setMessage(message.length() > 500 ? message.substring(0, 497) + "..." : message);
            notification.setTaskId(saved.getId());
            notificationRepository.save(notification);
        }
        activityLogger.log(ActivityType.TASK_CREATED,
                user.getFullName() + " a créé la tâche « " + saved.getTitle() + " »", user, project);
        return toResponse(saved);
    }

    @Transactional
    public TaskResponse updateTask(Long id, String title, String description, TaskPriority priority,
                                   TaskStatus status, LocalDate dueDate, Long assigneeId) {
        Task task = findTask(id);
        User user = currentUserService.getCurrentUser();
        Project project = task.getProject();
        if (!canManage(user, project)) {
            throw new ForbiddenOperationException("Vous ne pouvez pas modifier cette tâche");
        }
        if (dueDate != null && dueDate.isAfter(project.getDeadline())) {
            throw new BusinessRuleException("L'échéance de la tâche dépasse la date limite du projet");
        }
        task.setTitle(title.trim());
        task.setDescription(description);
        if (priority != null) {
            task.setPriority(priority);
        }
        if (status != null && status != task.getStatus()) {
            task.setStatus(status);
            if (status == TaskStatus.DONE) {
                task.setCompletedAt(LocalDateTime.now());
            } else {
                task.setCompletedAt(null);
            }
        }
        task.setDueDate(dueDate);
        User previousAssignee = task.getAssignee();
        if (assigneeId == null) {
            task.setAssignee(null);
        } else if (previousAssignee == null || !previousAssignee.getId().equals(assigneeId)) {
            User assignee = userRepository.findById(assigneeId)
                    .orElseThrow(() -> new ResourceNotFoundException("Utilisateur", assigneeId));
            if (!project.hasMember(assignee) && !project.getOwner().getId().equals(assignee.getId())) {
                throw new BusinessRuleException("La tâche doit être affectée à un membre du projet");
            }
            if (!assignee.isActive()) {
                throw new BusinessRuleException("Impossible d'affecter une tâche à un compte désactivé");
            }
            task.setAssignee(assignee);
            if (!assignee.getId().equals(user.getId())) {
                Notification notification = new Notification();
                notification.setRecipient(assignee);
                notification.setType(NotificationType.TASK_ASSIGNED);
                String message = user.getFullName() + " vous a affecté la tâche « " + task.getTitle()
                        + " » (projet " + project.getName() + ")";
                notification.setMessage(message.length() > 500 ? message.substring(0, 497) + "..." : message);
                notification.setTaskId(task.getId());
                notificationRepository.save(notification);
            }
        }
        activityLogger.log(ActivityType.TASK_UPDATED,
                user.getFullName() + " a modifié la tâche « " + task.getTitle() + " »", user, project);
        return toResponse(task);
    }

    @Transactional
    public TaskResponse assignTask(Long id, Long assigneeId) {
        Task task = findTask(id);
        User user = currentUserService.getCurrentUser();
        Project project = task.getProject();
        if (!canManage(user, project)) {
            throw new ForbiddenOperationException("Vous ne pouvez pas affecter cette tâche");
        }
        if (assigneeId == null) {
            task.setAssignee(null);
            activityLogger.log(ActivityType.TASK_ASSIGNED,
                    user.getFullName() + " a retiré l'affectation de « " + task.getTitle() + " »", user, project);
            return toResponse(task);
        }
        User assignee = userRepository.findById(assigneeId)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur", assigneeId));
        if (!project.hasMember(assignee) && !project.getOwner().getId().equals(assignee.getId())) {
            throw new BusinessRuleException("La tâche doit être affectée à un membre du projet");
        }
        if (!assignee.isActive()) {
            throw new BusinessRuleException("Impossible d'affecter une tâche à un compte désactivé");
        }
        task.setAssignee(assignee);
        if (!assignee.getId().equals(user.getId())) {
            Notification notification = new Notification();
            notification.setRecipient(assignee);
            notification.setType(NotificationType.TASK_ASSIGNED);
            String message = user.getFullName() + " vous a affecté la tâche « " + task.getTitle()
                    + " » (projet " + project.getName() + ")";
            notification.setMessage(message.length() > 500 ? message.substring(0, 497) + "..." : message);
            notification.setTaskId(task.getId());
            notificationRepository.save(notification);
        }
        activityLogger.log(ActivityType.TASK_ASSIGNED,
                user.getFullName() + " a affecté « " + task.getTitle() + " » à " + assignee.getFullName(),
                user, project);
        return toResponse(task);
    }

    /**
     * Change le statut d'une tâche. Le responsable du projet peut tout faire ;
     * le membre affecté peut faire avancer sa tâche jusqu'à REVIEW.
     */
    @Transactional
    public TaskResponse changeStatus(Long id, TaskStatus newStatus) {
        Task task = findTask(id);
        User user = currentUserService.getCurrentUser();
        Project project = task.getProject();
        boolean manager = canManage(user, project);
        boolean assignee = task.getAssignee() != null && task.getAssignee().getId().equals(user.getId());
        if (!manager && !assignee) {
            throw new ForbiddenOperationException("Vous ne pouvez pas modifier le statut de cette tâche");
        }
        if (project.getStatus() == ProjectStatus.ARCHIVED) {
            throw new BusinessRuleException("Le projet est archivé");
        }
        TaskStatus oldStatus = task.getStatus();
        if (oldStatus == newStatus) {
            return toResponse(task);
        }
        switch (newStatus) {
            case TODO:
                task.setCompletedAt(null);
                break;
            case IN_PROGRESS:
                task.setCompletedAt(null);
                break;
            case REVIEW:
                task.setCompletedAt(null);
                break;
            case DONE:
                if (!manager) {
                    throw new ForbiddenOperationException(
                            "Seul le responsable du projet peut valider une tâche (statut DONE)");
                }
                task.setCompletedAt(LocalDateTime.now());
                break;
            default:
                throw new BusinessRuleException("Statut inconnu");
        }
        task.setStatus(newStatus);
        if (!manager && project.getOwner() != null && !project.getOwner().getId().equals(user.getId())) {
            Notification notification = new Notification();
            notification.setRecipient(project.getOwner());
            notification.setType(NotificationType.TASK_STATUS_CHANGED);
            String message = user.getFullName() + " a passé « " + task.getTitle() + " » de "
                    + oldStatus + " à " + newStatus;
            notification.setMessage(message.length() > 500 ? message.substring(0, 497) + "..." : message);
            notification.setTaskId(task.getId());
            notificationRepository.save(notification);
        }
        activityLogger.log(ActivityType.TASK_STATUS_CHANGED,
                user.getFullName() + " a passé « " + task.getTitle() + " » à " + newStatus, user, project);
        return toResponse(task);
    }

    @Transactional
    public void deleteTask(Long id) {
        Task task = findTask(id);
        User user = currentUserService.getCurrentUser();
        Project project = task.getProject();
        if (!canManage(user, project)) {
            throw new ForbiddenOperationException("Vous ne pouvez pas supprimer cette tâche");
        }
        String title = task.getTitle();
        project.getTasks().remove(task);
        taskRepository.delete(task);
        activityLogger.log(ActivityType.TASK_DELETED,
                user.getFullName() + " a supprimé la tâche « " + title + " »", user, project);
    }

    private Task findTask(Long id) {
        return taskRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Tâche", id));
    }

    private boolean canView(User user, Project project) {
        if (user.getRole() == Role.ADMIN) {
            return true;
        }
        if (project.getOwner().getId().equals(user.getId())) {
            return true;
        }
        return project.hasMember(user);
    }

    private boolean canManage(User user, Project project) {
        if (user.getRole() == Role.ADMIN) {
            return true;
        }
        return user.getRole() == Role.PROJECT_MANAGER && project.getOwner().getId().equals(user.getId());
    }

    private int priorityWeight(TaskPriority priority) {
        switch (priority) {
            case URGENT:
                return 4;
            case HIGH:
                return 3;
            case MEDIUM:
                return 2;
            case LOW:
                return 1;
            default:
                return 0;
        }
    }

    private TaskResponse toResponse(Task task) {
        UserSummary assignee = null;
        if (task.getAssignee() != null) {
            User a = task.getAssignee();
            assignee = new UserSummary(a.getId(), a.getFirstName() + " " + a.getLastName(), a.getEmail(),
                    a.getRole(), a.getJobTitle());
        }
        User c = task.getCreatedBy();
        UserSummary createdBy = new UserSummary(c.getId(), c.getFirstName() + " " + c.getLastName(), c.getEmail(),
                c.getRole(), c.getJobTitle());
        boolean overdue = task.getDueDate() != null && task.getDueDate().isBefore(LocalDate.now())
                && task.getStatus() != TaskStatus.DONE;
        return new TaskResponse(task.getId(), task.getTitle(), task.getDescription(), task.getStatus(),
                task.getPriority(), task.getDueDate(), task.getProject().getId(), task.getProject().getName(),
                assignee, createdBy, overdue, task.getCreatedAt(), task.getUpdatedAt(), task.getCompletedAt());
    }
}
