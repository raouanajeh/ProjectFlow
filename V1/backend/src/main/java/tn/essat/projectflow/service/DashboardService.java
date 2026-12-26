package tn.essat.projectflow.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.essat.projectflow.dto.dashboard.ActivityResponse;
import tn.essat.projectflow.dto.dashboard.DashboardResponse;
import tn.essat.projectflow.dto.task.TaskResponse;
import tn.essat.projectflow.dto.user.UserSummary;
import tn.essat.projectflow.entity.Activity;
import tn.essat.projectflow.entity.Project;
import tn.essat.projectflow.entity.ProjectStatus;
import tn.essat.projectflow.entity.Role;
import tn.essat.projectflow.entity.Task;
import tn.essat.projectflow.entity.TaskPriority;
import tn.essat.projectflow.entity.TaskStatus;
import tn.essat.projectflow.entity.User;
import tn.essat.projectflow.repository.ActivityRepository;
import tn.essat.projectflow.repository.ProjectRepository;
import tn.essat.projectflow.security.CurrentUserService;

/**
 * Calcule les indicateurs du tableau de bord.
 */
@Service
public class DashboardService {

    private final ProjectRepository projectRepository;
    private final ActivityRepository activityRepository;
    private final CurrentUserService currentUserService;

    public DashboardService(ProjectRepository projectRepository, ActivityRepository activityRepository,
                            CurrentUserService currentUserService) {
        this.projectRepository = projectRepository;
        this.activityRepository = activityRepository;
        this.currentUserService = currentUserService;
    }

    @Transactional(readOnly = true)
    public DashboardResponse getDashboard() {
        User user = currentUserService.getCurrentUser();
        List<Project> projects;
        if (user.getRole() == Role.ADMIN) {
            projects = projectRepository.findAll();
        } else {
            projects = projectRepository.findVisibleForUser(user.getId());
        }
        long totalProjects = 0;
        long activeProjects = 0;
        long totalTasks = 0;
        long completedTasks = 0;
        long overdueTasks = 0;
        long myOpenTasks = 0;
        Map<TaskStatus, Long> byStatus = new EnumMap<>(TaskStatus.class);
        for (TaskStatus s : TaskStatus.values()) {
            byStatus.put(s, 0L);
        }
        Map<TaskPriority, Long> byPriority = new EnumMap<>(TaskPriority.class);
        for (TaskPriority p : TaskPriority.values()) {
            byPriority.put(p, 0L);
        }
        List<Task> upcoming = new ArrayList<>();
        LocalDate today = LocalDate.now();
        List<Long> projectIds = new ArrayList<>();
        for (Project project : projects) {
            projectIds.add(project.getId());
            if (project.getStatus() == ProjectStatus.ARCHIVED) {
                continue;
            }
            totalProjects++;
            if (project.getStatus() == ProjectStatus.ACTIVE) {
                activeProjects++;
            }
            for (Task task : project.getTasks()) {
                totalTasks++;
                byStatus.put(task.getStatus(), byStatus.get(task.getStatus()) + 1);
                byPriority.put(task.getPriority(), byPriority.get(task.getPriority()) + 1);
                if (task.getStatus() == TaskStatus.DONE) {
                    completedTasks++;
                } else {
                    if (task.getDueDate() != null) {
                        if (task.getDueDate().isBefore(today)) {
                            overdueTasks++;
                        } else if (!task.getDueDate().isAfter(today.plusDays(7))) {
                            upcoming.add(task);
                        }
                    }
                    if (task.getAssignee() != null && task.getAssignee().getId().equals(user.getId())) {
                        myOpenTasks++;
                    }
                }
            }
        }
        int progress = totalTasks == 0 ? 0 : (int) Math.round(completedTasks * 100.0 / totalTasks);
        upcoming.sort(Comparator.comparing(Task::getDueDate));
        List<TaskResponse> upcomingResponses = new ArrayList<>();
        for (Task task : upcoming) {
            if (upcomingResponses.size() >= 5) {
                break;
            }
            UserSummary assignee = null;
            if (task.getAssignee() != null) {
                User a = task.getAssignee();
                assignee = new UserSummary(a.getId(), a.getFirstName() + " " + a.getLastName(), a.getEmail(),
                        a.getRole(), a.getJobTitle());
            }
            User c = task.getCreatedBy();
            UserSummary createdBy = new UserSummary(c.getId(), c.getFirstName() + " " + c.getLastName(),
                    c.getEmail(), c.getRole(), c.getJobTitle());
            boolean overdue = task.getDueDate() != null && task.getDueDate().isBefore(LocalDate.now())
                    && task.getStatus() != TaskStatus.DONE;
            upcomingResponses.add(new TaskResponse(task.getId(), task.getTitle(), task.getDescription(),
                    task.getStatus(), task.getPriority(), task.getDueDate(), task.getProject().getId(),
                    task.getProject().getName(), assignee, createdBy, overdue, task.getCreatedAt(),
                    task.getUpdatedAt(), task.getCompletedAt()));
        }
        List<Activity> activities;
        if (user.getRole() == Role.ADMIN) {
            activities = activityRepository.findTop10ByOrderByCreatedAtDescIdDesc();
        } else if (projectIds.isEmpty()) {
            activities = List.of();
        } else {
            activities = activityRepository.findTop10ByProjectIdInOrderByCreatedAtDescIdDesc(projectIds);
        }
        List<ActivityResponse> activityResponses = new ArrayList<>();
        for (Activity activity : activities) {
            String actorName = activity.getActor() == null ? "Système"
                    : activity.getActor().getFirstName() + " " + activity.getActor().getLastName();
            Long activityProjectId = activity.getProject() == null ? null : activity.getProject().getId();
            String projectName = activity.getProject() == null ? null : activity.getProject().getName();
            activityResponses.add(new ActivityResponse(activity.getId(), activity.getType(),
                    activity.getDescription(), actorName, activityProjectId, projectName, activity.getCreatedAt()));
        }
        return new DashboardResponse(totalProjects, activeProjects, totalTasks, completedTasks, overdueTasks,
                progress, myOpenTasks, byStatus, byPriority, activityResponses, upcomingResponses);
    }
}
