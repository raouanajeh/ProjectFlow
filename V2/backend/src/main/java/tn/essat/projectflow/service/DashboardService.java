package tn.essat.projectflow.service;

import java.util.List;
import java.util.Map;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.essat.projectflow.common.Percentages;
import tn.essat.projectflow.config.DashboardProperties;
import tn.essat.projectflow.dto.dashboard.ActivityResponse;
import tn.essat.projectflow.dto.dashboard.DashboardResponse;
import tn.essat.projectflow.entity.Project;
import tn.essat.projectflow.entity.ProjectStatus;
import tn.essat.projectflow.entity.Role;
import tn.essat.projectflow.entity.TaskStatus;
import tn.essat.projectflow.entity.User;
import tn.essat.projectflow.mapper.ActivityMapper;
import tn.essat.projectflow.repository.ActivityRepository;
import tn.essat.projectflow.security.ProjectAccessPolicy;

/** Assemble les indicateurs du tableau de bord de l'utilisateur connecté. */
@Service
@Transactional(readOnly = true)
public class DashboardService {

    private final ProjectAccessPolicy accessPolicy;
    private final TaskStatisticsService statistics;
    private final ActivityRepository activityRepository;
    private final ActivityMapper activityMapper;
    private final DashboardProperties properties;

    public DashboardService(ProjectAccessPolicy accessPolicy, TaskStatisticsService statistics,
                            ActivityRepository activityRepository, ActivityMapper activityMapper,
                            DashboardProperties properties) {
        this.accessPolicy = accessPolicy;
        this.statistics = statistics;
        this.activityRepository = activityRepository;
        this.activityMapper = activityMapper;
        this.properties = properties;
    }

    public DashboardResponse getDashboard() {
        User user = accessPolicy.currentUser();
        List<Project> visible = accessPolicy.visibleProjects(user);
        List<Project> current = visible.stream().filter(project -> !project.isArchived()).toList();
        List<Long> ids = current.stream().map(Project::getId).toList();
        long activeProjects = current.stream().filter(project -> project.getStatus() == ProjectStatus.ACTIVE).count();
        Map<TaskStatus, Long> byStatus = statistics.countByStatus(ids);
        long total = byStatus.values().stream().mapToLong(Long::longValue).sum();
        long completed = byStatus.get(TaskStatus.DONE);
        return new DashboardResponse(current.size(), activeProjects, total, completed,
                statistics.countOverdue(ids), Percentages.of(completed, total),
                statistics.countOpenAssignedTo(ids, user.getId()), byStatus, statistics.countByPriority(ids),
                recentActivities(user, visible), statistics.upcomingDeadlines(ids));
    }

    /** Toutes les activités pour l'administrateur, sinon celles de ses projets (archivés compris). */
    private List<ActivityResponse> recentActivities(User user, List<Project> visible) {
        PageRequest page = PageRequest.of(0, properties.recentActivityLimit());
        if (user.hasRole(Role.ADMIN)) {
            return activityRepository.findRecent(page).stream().map(activityMapper::toResponse).toList();
        }
        List<Long> ids = visible.stream().map(Project::getId).toList();
        if (ids.isEmpty()) {
            return List.of();
        }
        return activityRepository.findRecentForProjects(ids, page).stream().map(activityMapper::toResponse).toList();
    }
}
