import { Role, UserSummary } from './user.model';

export type ProjectStatus = 'ACTIVE' | 'ON_HOLD' | 'COMPLETED' | 'ARCHIVED';

export interface Member {
  userId: number;
  fullName: string;
  email: string;
  role: Role;
  jobTitle: string | null;
  joinedAt: string;
  assignedTaskCount: number;
}

export interface Project {
  id: number;
  name: string;
  description: string | null;
  startDate: string;
  deadline: string;
  status: ProjectStatus;
  owner: UserSummary;
  members: Member[];
  taskCount: number;
  completedTaskCount: number;
  progress: number;
  overdue: boolean;
  createdAt: string;
}

export interface ProjectRequest {
  name: string;
  description?: string | null;
  startDate: string;
  deadline: string;
  status?: ProjectStatus | null;
}
