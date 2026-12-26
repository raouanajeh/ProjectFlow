package tn.essat.projectflow.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.essat.projectflow.dto.project.MemberResponse;
import tn.essat.projectflow.dto.project.ProjectRequest;
import tn.essat.projectflow.dto.project.ProjectResponse;
import tn.essat.projectflow.dto.user.UserSummary;
import tn.essat.projectflow.entity.ActivityType;
import tn.essat.projectflow.entity.Notification;
import tn.essat.projectflow.entity.NotificationType;
import tn.essat.projectflow.entity.Project;
import tn.essat.projectflow.entity.ProjectMember;
import tn.essat.projectflow.entity.ProjectStatus;
import tn.essat.projectflow.entity.Role;
import tn.essat.projectflow.entity.Task;
import tn.essat.projectflow.entity.TaskStatus;
import tn.essat.projectflow.entity.User;
import tn.essat.projectflow.exception.BusinessRuleException;
import tn.essat.projectflow.exception.ConflictException;
import tn.essat.projectflow.exception.ForbiddenOperationException;
import tn.essat.projectflow.exception.ResourceNotFoundException;
import tn.essat.projectflow.repository.ActivityRepository;
import tn.essat.projectflow.repository.NotificationRepository;
import tn.essat.projectflow.repository.ProjectMemberRepository;
import tn.essat.projectflow.repository.ProjectRepository;
import tn.essat.projectflow.repository.UserRepository;
import tn.essat.projectflow.security.CurrentUserService;

/**
 * Gestion des projets et de leurs membres.
 */
@Service
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final UserRepository userRepository;
    private final NotificationRepository notificationRepository;
    private final CurrentUserService currentUserService;
    private final ActivityLogger activityLogger;

    public ProjectService(ProjectRepository projectRepository, ProjectMemberRepository projectMemberRepository,
                          UserRepository userRepository, NotificationRepository notificationRepository,
                          ActivityRepository activityRepository, CurrentUserService currentUserService) {
        this.projectRepository = projectRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.userRepository = userRepository;
        this.notificationRepository = notificationRepository;
        this.currentUserService = currentUserService;
        this.activityLogger = new ActivityLogger(activityRepository);
    }

    @Transactional(readOnly = true)
    public List<ProjectResponse> listProjects(String search, ProjectStatus status) {
        User user = currentUserService.getCurrentUser();
        List<Project> projects;
        if (user.getRole() == Role.ADMIN) {
            projects = projectRepository.findAllByOrderByCreatedAtDesc();
        } else {
            projects = projectRepository.findVisibleForUser(user.getId());
        }
        List<ProjectResponse> result = new ArrayList<>();
        for (Project project : projects) {
            if (status != null && project.getStatus() != status) {
                continue;
            }
            if (search != null && !search.isBlank()
                    && !project.getName().toLowerCase(Locale.ROOT).contains(search.trim().toLowerCase(Locale.ROOT))) {
                continue;
            }
            result.add(toResponse(project));
        }
        return result;
    }

    @Transactional(readOnly = true)
    public ProjectResponse getProject(Long id) {
        Project project = findProject(id);
        User user = currentUserService.getCurrentUser();
        if (!canView(user, project)) {
            throw new ForbiddenOperationException("Vous n'avez pas accès à ce projet");
        }
        return toResponse(project);
    }

    @Transactional
    public ProjectResponse createProject(ProjectRequest request) {
        User user = currentUserService.getCurrentUser();
        if (user.getRole() == Role.TEAM_MEMBER) {
            throw new ForbiddenOperationException("Seuls les responsables de projet peuvent créer un projet");
        }
        Project project = new Project();
        project.setName(request.name().trim());
        project.setDescription(request.description());
        project.setStartDate(request.startDate());
        project.setDeadline(request.deadline());
        project.setStatus(request.status() == null ? ProjectStatus.ACTIVE : request.status());
        project.setOwner(user);
        Project saved = projectRepository.save(project);
        activityLogger.log(ActivityType.PROJECT_CREATED,
                user.getFullName() + " a créé le projet « " + saved.getName() + " »", user, saved);
        return toResponse(saved);
    }

    @Transactional
    public ProjectResponse updateProject(Long id, ProjectRequest request) {
        Project project = findProject(id);
        User user = currentUserService.getCurrentUser();
        if (!canManage(user, project)) {
            throw new ForbiddenOperationException("Vous ne pouvez pas modifier ce projet");
        }
        project.setName(request.name().trim());
        project.setDescription(request.description());
        project.setStartDate(request.startDate());
        project.setDeadline(request.deadline());
        if (request.status() != null) {
            project.setStatus(request.status());
        }
        activityLogger.log(ActivityType.PROJECT_UPDATED,
                user.getFullName() + " a modifié le projet « " + project.getName() + " »", user, project);
        return toResponse(project);
    }

    @Transactional
    public ProjectResponse archiveProject(Long id) {
        Project project = findProject(id);
        User user = currentUserService.getCurrentUser();
        if (!canManage(user, project)) {
            throw new ForbiddenOperationException("Vous ne pouvez pas archiver ce projet");
        }
        if (project.getStatus() == ProjectStatus.ARCHIVED) {
            throw new BusinessRuleException("Le projet est déjà archivé");
        }
        project.setStatus(ProjectStatus.ARCHIVED);
        activityLogger.log(ActivityType.PROJECT_ARCHIVED,
                user.getFullName() + " a archivé le projet « " + project.getName() + " »", user, project);
        return toResponse(project);
    }

    @Transactional
    public void deleteProject(Long id) {
        Project project = findProject(id);
        User user = currentUserService.getCurrentUser();
        if (!canManage(user, project)) {
            throw new ForbiddenOperationException("Vous ne pouvez pas supprimer ce projet");
        }
        String name = project.getName();
        projectRepository.delete(project);
        activityLogger.log(ActivityType.PROJECT_DELETED,
                user.getFullName() + " a supprimé le projet « " + name + " »", user, null);
    }

    @Transactional(readOnly = true)
    public List<MemberResponse> listMembers(Long projectId) {
        Project project = findProject(projectId);
        User user = currentUserService.getCurrentUser();
        if (!canView(user, project)) {
            throw new ForbiddenOperationException("Vous n'avez pas accès à ce projet");
        }
        return project.getMembers().stream().map(member -> toMemberResponse(member, project)).toList();
    }

    @Transactional
    public MemberResponse addMember(Long projectId, Long userId) {
        Project project = findProject(projectId);
        User user = currentUserService.getCurrentUser();
        if (!canManage(user, project)) {
            throw new ForbiddenOperationException("Vous ne pouvez pas gérer les membres de ce projet");
        }
        User newMember = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur", userId));
        if (!newMember.isActive()) {
            throw new BusinessRuleException("Impossible d'ajouter un compte désactivé");
        }
        if (projectMemberRepository.existsByProjectIdAndUserId(projectId, userId)) {
            throw new ConflictException("Cet utilisateur est déjà membre du projet");
        }
        ProjectMember member = new ProjectMember(project, newMember);
        project.addMember(member);
        projectMemberRepository.save(member);

        Notification notification = new Notification();
        notification.setRecipient(newMember);
        notification.setType(NotificationType.PROJECT_MEMBER_ADDED);
        String message = user.getFullName() + " vous a ajouté au projet « " + project.getName() + " »";
        notification.setMessage(message.length() > 500 ? message.substring(0, 497) + "..." : message);
        notificationRepository.save(notification);

        activityLogger.log(ActivityType.MEMBER_ADDED,
                user.getFullName() + " a ajouté " + newMember.getFullName() + " au projet « "
                        + project.getName() + " »", user, project);
        return toMemberResponse(member, project);
    }

    @Transactional
    public void removeMember(Long projectId, Long userId) {
        Project project = findProject(projectId);
        User user = currentUserService.getCurrentUser();
        if (!canManage(user, project)) {
            throw new ForbiddenOperationException("Vous ne pouvez pas gérer les membres de ce projet");
        }
        ProjectMember member = projectMemberRepository.findByProjectIdAndUserId(projectId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Membre", userId));
        for (Task task : project.getTasks()) {
            if (task.getAssignee() != null && task.getAssignee().getId().equals(userId)) {
                task.setAssignee(null);
            }
        }
        project.getMembers().remove(member);
        activityLogger.log(ActivityType.MEMBER_REMOVED,
                user.getFullName() + " a retiré " + member.getUser().getFullName() + " du projet « "
                        + project.getName() + " »", user, project);
    }

    private Project findProject(Long id) {
        return projectRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Projet", id));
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

    private ProjectResponse toResponse(Project project) {
        long total = project.getTasks().size();
        long done = 0;
        for (Task task : project.getTasks()) {
            if (task.getStatus() == TaskStatus.DONE) {
                done++;
            }
        }
        int progress = total == 0 ? 0 : (int) Math.round(done * 100.0 / total);
        boolean overdue = project.getDeadline().isBefore(LocalDate.now())
                && project.getStatus() != ProjectStatus.COMPLETED
                && project.getStatus() != ProjectStatus.ARCHIVED;
        User owner = project.getOwner();
        UserSummary ownerSummary = new UserSummary(owner.getId(), owner.getFirstName() + " " + owner.getLastName(),
                owner.getEmail(), owner.getRole(), owner.getJobTitle());
        List<MemberResponse> members = project.getMembers().stream()
                .map(member -> toMemberResponse(member, project)).toList();
        return new ProjectResponse(project.getId(), project.getName(), project.getDescription(),
                project.getStartDate(), project.getDeadline(), project.getStatus(), ownerSummary, members,
                total, done, progress, overdue, project.getCreatedAt());
    }

    private MemberResponse toMemberResponse(ProjectMember member, Project project) {
        User user = member.getUser();
        long assigned = project.getTasks().stream()
                .filter(task -> task.getAssignee() != null && task.getAssignee().getId().equals(user.getId()))
                .count();
        return new MemberResponse(user.getId(), user.getFirstName() + " " + user.getLastName(), user.getEmail(),
                user.getRole(), user.getJobTitle(), member.getJoinedAt(), assigned);
    }
}
