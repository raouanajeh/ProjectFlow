export type Role = 'ADMIN' | 'PROJECT_MANAGER' | 'TEAM_MEMBER';

export interface User {
  id: number;
  firstName: string;
  lastName: string;
  fullName: string;
  email: string;
  role: Role;
  jobTitle: string | null;
  active: boolean;
  createdAt: string;
}

export interface UserSummary {
  id: number;
  fullName: string;
  email: string;
  role: Role;
  jobTitle: string | null;
}

export interface CreateUserRequest {
  firstName: string;
  lastName: string;
  email: string;
  password: string;
  role: Role;
  jobTitle?: string | null;
}

export interface UpdateProfileRequest {
  firstName: string;
  lastName: string;
  jobTitle?: string | null;
}

export interface ChangePasswordRequest {
  currentPassword: string;
  newPassword: string;
}
