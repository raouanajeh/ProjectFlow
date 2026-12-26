package tn.essat.projectflow.service;

import java.util.List;
import java.util.function.Predicate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.essat.projectflow.common.TextUtils;
import tn.essat.projectflow.dto.project.ProjectRequest;
import tn.essat.projectflow.dto.project.ProjectResponse;
import tn.essat.projectflow.entity.Project;
import tn.essat.projectflow.entity.ProjectStatus;
import tn.essat.projectflow.entity.User;
import tn.essat.projectflow.exception.BusinessRuleException;
import tn.essat.projectflow.mapper.ProjectMapper;
import tn.essat.projectflow.repository.ProjectRepository;
import tn.essat.projectflow.security.ProjectAccessPolicy;

/** Gestion du cycle de vie des projets (création, modification, archivage, suppression). */
@Service
@Transactional
public class ProjectService {

    private static final String MANAGE_DENIED = "Vous ne pouvez pas modifier ce projet";

    private final ProjectRepository projectRepository;
    private final ProjectAccessPolicy accessPolicy;
    private final ProjectEventPublisher events;
    private final ProjectMapper projectMapper;

    public ProjectService(ProjectRepository projectRepository, ProjectAccessPolicy accessPolicy,
                          ProjectEventPublisher events, ProjectMapper projectMapper) {
        this.projectRepository = projectRepository;
        this.accessPolicy = accessPolicy;
        this.events = events;
        this.projectMapper = projectMapper;
    }

    @Transactional(readOnly = true)
    public List<ProjectResponse> listProjects(String search, ProjectStatus status) {
        Predicate<Project> matchesStatus = project -> status == null || project.getStatus() == status;
        Predicate<Project> matchesSearch = project -> search == null || search.isBlank()
                || TextUtils.containsIgnoreCase(project.getName(), search.trim());
        return accessPolicy.visibleProjects(accessPolicy.currentUser()).stream()
                .filter(matchesStatus.and(matchesSearch))
                .map(projectMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProjectResponse getProject(Long id) {
        return projectMapper.toResponse(accessPolicy.loadViewable(id));
    }

    public ProjectResponse createProject(ProjectRequest request) {
        User actor = accessPolicy.currentUser();
        accessPolicy.requireProjectCreator(actor);
        Project project = new Project();
        project.setOwner(actor);
        applyDetails(project, request);
        project.setStatus(request.status() == null ? ProjectStatus.ACTIVE : request.status());
        Project saved = projectRepository.save(project);
        events.created(saved, actor);
        return projectMapper.toResponse(saved);
    }

    public ProjectResponse updateProject(Long id, ProjectRequest request) {
        Project project = accessPolicy.loadManageable(id, MANAGE_DENIED);
        applyDetails(project, request);
        if (request.status() != null) {
            project.setStatus(request.status());
        }
        events.updated(project, accessPolicy.currentUser());
        return projectMapper.toResponse(project);
    }

    public ProjectResponse archiveProject(Long id) {
        Project project = accessPolicy.loadManageable(id, "Vous ne pouvez pas archiver ce projet");
        if (project.isArchived()) {
            throw new BusinessRuleException("Le projet est déjà archivé");
        }
        project.setStatus(ProjectStatus.ARCHIVED);
        events.archived(project, accessPolicy.currentUser());
        return projectMapper.toResponse(project);
    }

    public void deleteProject(Long id) {
        Project project = accessPolicy.loadManageable(id, "Vous ne pouvez pas supprimer ce projet");
        projectRepository.delete(project);
        events.deleted(project.getName(), accessPolicy.currentUser());
    }

    private static void applyDetails(Project project, ProjectRequest request) {
        project.setName(request.name().trim());
        project.setDescription(request.description());
        project.setStartDate(request.startDate());
        project.setDeadline(request.deadline());
    }
}
