export interface AppNotification {
  id: number;
  type: 'TASK_ASSIGNED' | 'TASK_STATUS_CHANGED' | 'PROJECT_MEMBER_ADDED';
  message: string;
  taskId: number | null;
  read: boolean;
  createdAt: string;
}
