package tn.essat.projectflow.dto.dashboard;

import java.util.List;
import java.util.Map;
import tn.essat.projectflow.dto.task.TaskResponse;
import tn.essat.projectflow.entity.TaskPriority;
import tn.essat.projectflow.entity.TaskStatus;

public record DashboardResponse(
        long totalProjects,
        long activeProjects,
        long totalTasks,
        long completedTasks,
        long overdueTasks,
        int globalProgress,
        long myOpenTasks,
        Map<TaskStatus, Long> tasksByStatus,
        Map<TaskPriority, Long> tasksByPriority,
        List<ActivityResponse> recentActivities,
        List<TaskResponse> upcomingDeadlines) {
}
