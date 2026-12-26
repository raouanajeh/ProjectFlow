import { Pipe, PipeTransform } from '@angular/core';
import { ProjectStatus } from '../../core/models/project.model';
import { TaskPriority, TaskStatus } from '../../core/models/task.model';
import { Role } from '../../core/models/user.model';
import { PROJECT_STATUS_LABELS, ROLE_LABELS, TASK_PRIORITY_LABELS, TASK_STATUS_LABELS } from '../utils/labels';

@Pipe({ name: 'taskStatusLabel' })
export class TaskStatusLabelPipe implements PipeTransform {
  transform(status: TaskStatus): string {
    return TASK_STATUS_LABELS[status] ?? status;
  }
}

@Pipe({ name: 'taskPriorityLabel' })
export class TaskPriorityLabelPipe implements PipeTransform {
  transform(priority: TaskPriority): string {
    return TASK_PRIORITY_LABELS[priority] ?? priority;
  }
}

@Pipe({ name: 'projectStatusLabel' })
export class ProjectStatusLabelPipe implements PipeTransform {
  transform(status: ProjectStatus): string {
    return PROJECT_STATUS_LABELS[status] ?? status;
  }
}

@Pipe({ name: 'roleLabel' })
export class RoleLabelPipe implements PipeTransform {
  transform(role: Role): string {
    return ROLE_LABELS[role] ?? role;
  }
}
