import { Task, TaskPriority, TaskStatus } from './task.model';

export interface Activity {
  id: number;
  type: string;
  description: string;
  actorName: string;
  projectId: number | null;
  projectName: string | null;
  createdAt: string;
}

export interface Dashboard {
  totalProjects: number;
  activeProjects: number;
  totalTasks: number;
  completedTasks: number;
  overdueTasks: number;
  globalProgress: number;
  myOpenTasks: number;
  tasksByStatus: Record<TaskStatus, number>;
  tasksByPriority: Record<TaskPriority, number>;
  recentActivities: Activity[];
  upcomingDeadlines: Task[];
}
