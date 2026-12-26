import { UserSummary } from './user.model';

export type TaskStatus = 'TODO' | 'IN_PROGRESS' | 'REVIEW' | 'DONE';
export type TaskPriority = 'LOW' | 'MEDIUM' | 'HIGH' | 'URGENT';

export const TASK_STATUSES: TaskStatus[] = ['TODO', 'IN_PROGRESS', 'REVIEW', 'DONE'];
export const TASK_PRIORITIES: TaskPriority[] = ['LOW', 'MEDIUM', 'HIGH', 'URGENT'];

export interface Task {
  id: number;
  title: string;
  description: string | null;
  status: TaskStatus;
  priority: TaskPriority;
  dueDate: string | null;
  projectId: number;
  projectName: string;
  assignee: UserSummary | null;
  createdBy: UserSummary;
  overdue: boolean;
  createdAt: string;
  updatedAt: string;
  completedAt: string | null;
}

export interface TaskRequest {
  title: string;
  description?: string | null;
  priority?: TaskPriority | null;
  status?: TaskStatus | null;
  dueDate?: string | null;
  projectId: number;
  assigneeId?: number | null;
}

export interface TaskFilter {
  search?: string | null;
  status?: TaskStatus | null;
  priority?: TaskPriority | null;
  projectId?: number | null;
  assigneeId?: number | null;
  dueFrom?: string | null;
  dueTo?: string | null;
  overdue?: boolean | null;
}
