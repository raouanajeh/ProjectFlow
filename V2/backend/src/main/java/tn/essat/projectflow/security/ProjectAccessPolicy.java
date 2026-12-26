package tn.essat.projectflow.security;

import java.util.List;
import org.springframework.stereotype.Component;
import tn.essat.projectflow.entity.Project;
import tn.essat.projectflow.entity.Role;
import tn.essat.projectflow.entity.Task;
import tn.essat.projectflow.entity.TaskStatus;
import tn.essat.projectflow.entity.User;
import tn.essat.projectflow.exception.ForbiddenOperationException;
import tn.essat.projectflow.exception.ResourceNotFoundException;
import tn.essat.projectflow.repository.ProjectRepository;

/**
 * Règles d'accès aux projets et aux tâches, regroupées en un seul endroit
 * (elles étaient recopiées dans plusieurs services en v1).
 */
@Component
public class ProjectAccessPolicy {

    private final CurrentUserService currentUserService;
    private final ProjectRepository projectRepository;

    public ProjectAccessPolicy(CurrentUserService currentUserService, ProjectRepository projectRepository) {
        this.currentUserService = currentUserService;
        this.projectRepository = projectRepository;
    }

    public User currentUser() {
        return currentUserService.getCurrentUser();
    }

    public boolean canView(User user, Project project) {
        return user.hasRole(Role.ADMIN) || project.acceptsAssignee(user);
    }

    public boolean canManage(User user, Project project) {
        return user.hasRole(Role.ADMIN) || (user.hasRole(Role.PROJECT_MANAGER) && project.isOwnedBy(user));
    }

    /** Projets visibles par l'utilisateur : tous pour l'administrateur, sinon ceux dont il est responsable ou membre. */
    public List<Project> visibleProjects(User user) {
        if (user.hasRole(Role.ADMIN)) {
            return projectRepository.findAllByOrderByCreatedAtDesc();
        }
        return projectRepository.findVisibleForUser(user.getId());
    }

    /** Charge un projet et vérifie que l'utilisateur connecté peut le consulter. */
    public Project loadViewable(Long projectId) {
        Project project = findProject(projectId);
        requireView(currentUser(), project, "Vous n'avez pas accès à ce projet");
        return project;
    }

    /** Charge un projet et vérifie que l'utilisateur connecté peut le gérer. */
    public Project loadManageable(Long projectId, String deniedMessage) {
        Project project = findProject(projectId);
        requireManage(currentUser(), project, deniedMessage);
        return project;
    }

    public void requireView(User user, Project project, String deniedMessage) {
        if (!canView(user, project)) {
            throw new ForbiddenOperationException(deniedMessage);
        }
    }

    public void requireManage(User user, Project project, String deniedMessage) {
        if (!canManage(user, project)) {
            throw new ForbiddenOperationException(deniedMessage);
        }
    }

    public void requireProjectCreator(User user) {
        if (user.hasRole(Role.TEAM_MEMBER)) {
            throw new ForbiddenOperationException("Seuls les responsables de projet peuvent créer un projet");
        }
    }

    /** Le responsable du projet ou le membre affecté peuvent changer le statut d'une tâche. */
    public void requireStatusParticipant(User user, Task task) {
        if (!canManage(user, task.getProject()) && !task.isAssignedTo(user)) {
            throw new ForbiddenOperationException("Vous ne pouvez pas modifier le statut de cette tâche");
        }
    }

    /** Certains statuts (DONE) exigent la validation du responsable du projet. */
    public void requireApproval(User user, Task task, TaskStatus target) {
        if (target.requiresManagerApproval() && !canManage(user, task.getProject())) {
            throw new ForbiddenOperationException(
                    "Seul le responsable du projet peut valider une tâche (statut DONE)");
        }
    }

    private Project findProject(Long id) {
        return projectRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Projet", id));
    }
}
