import { ChangeDetectionStrategy, Component, OnInit, computed, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatDatepickerModule } from '@angular/material/datepicker';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { Project } from '../../../core/models/project.model';
import { Task, TaskPriority, TaskStatus } from '../../../core/models/task.model';
import { AuthService } from '../../../core/services/auth.service';
import { extractErrorMessage } from '../../../core/services/notify.service';
import { ProjectService } from '../../../core/services/project.service';
import { TaskService } from '../../../core/services/task.service';
import { fromIsoDate, toIsoDate } from '../../../shared/utils/validators';
import { FIELD_LIMITS } from '../../../shared/utils/constraints';
import { TASK_PRIORITY_LABELS, TASK_STATUS_LABELS, toOptions } from '../../../shared/utils/labels';

const DEFAULT_PRIORITY: TaskPriority = 'MEDIUM';
const DEFAULT_STATUS: TaskStatus = 'TODO';

interface TaskFormValues {
  title: string;
  description: string;
  projectId: number | null;
  assigneeId: number | null;
  priority: TaskPriority;
  status: TaskStatus;
  dueDate: Date | null;
}

function valuesFromTask(task: Task): TaskFormValues {
  return {
    title: task.title,
    description: task.description ?? '',
    projectId: task.projectId,
    assigneeId: task.assignee?.id ?? null,
    priority: task.priority,
    status: task.status,
    dueDate: fromIsoDate(task.dueDate),
  };
}

function emptyValues(projectId: number | null): TaskFormValues {
  return {
    title: '', description: '', projectId, assigneeId: null,
    priority: DEFAULT_PRIORITY, status: DEFAULT_STATUS, dueDate: null,
  };
}

export interface TaskFormDialogData {
  task?: Task | null;
  projectId?: number | null;
}

@Component({
  selector: 'app-task-form-dialog',
  imports: [ReactiveFormsModule, MatDialogModule, MatFormFieldModule, MatInputModule, MatSelectModule, MatDatepickerModule, MatButtonModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './task-form-dialog.component.html',
})
export class TaskFormDialogComponent implements OnInit {
  private readonly taskService = inject(TaskService);
  private readonly projectService = inject(ProjectService);
  private readonly auth = inject(AuthService);
  private readonly dialogRef = inject(MatDialogRef<TaskFormDialogComponent, Task>);
  private readonly fb = inject(FormBuilder);
  readonly data = inject<TaskFormDialogData>(MAT_DIALOG_DATA);
  readonly task = this.data.task ?? null;

  readonly projects = signal<Project[]>([]);
  readonly saving = signal(false);
  readonly errorMessage = signal<string | null>(null);

  readonly priorities = toOptions(TASK_PRIORITY_LABELS);
  readonly statuses = toOptions(TASK_STATUS_LABELS);
  readonly form = this.buildForm(this.task, this.data.projectId ?? null);

  private readonly selectedProjectId = toSignal(this.form.controls.projectId.valueChanges, {
    initialValue: this.form.controls.projectId.value,
  });

  readonly selectedProject = computed(() =>
    this.projects().find((project) => project.id === this.selectedProjectId()) ?? null,
  );

  readonly assignableUsers = computed(() => {
    const project = this.selectedProject();
    if (!project) {
      return [];
    }
    const owner = { id: project.owner.id, fullName: project.owner.fullName };
    const members = project.members.map((member) => ({ id: member.userId, fullName: member.fullName }));
    return [owner, ...members];
  });

  ngOnInit(): void {
    if (this.task) {
      this.form.controls.projectId.disable();
    }
    this.projectService.list().subscribe({
      next: (projects) => this.projects.set(projects.filter((project) => this.canManage(project))),
      error: (error) => this.errorMessage.set(extractErrorMessage(error)),
    });
    this.form.controls.projectId.valueChanges.subscribe(() => this.form.controls.assigneeId.setValue(null));
  }

  save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const value = this.form.getRawValue();
    const request = {
      title: value.title ?? '',
      description: value.description,
      projectId: Number(value.projectId),
      assigneeId: value.assigneeId,
      priority: value.priority,
      status: value.status,
      dueDate: toIsoDate(value.dueDate),
    };
    this.saving.set(true);
    const call = this.task ? this.taskService.update(this.task.id, request) : this.taskService.create(request);
    call.subscribe({
      next: (task) => this.dialogRef.close(task),
      error: (error) => {
        this.saving.set(false);
        this.errorMessage.set(extractErrorMessage(error, "Impossible d'enregistrer la tâche"));
      },
    });
  }

  /** Construit le formulaire, prérempli en modification ou avec le projet choisi en création. */
  private buildForm(task: Task | null, projectId: number | null) {
    const initial = task ? valuesFromTask(task) : emptyValues(projectId);
    return this.fb.group({
      title: [initial.title, [Validators.required, Validators.maxLength(FIELD_LIMITS.taskTitle)]],
      description: [initial.description, Validators.maxLength(FIELD_LIMITS.taskDescription)],
      projectId: [initial.projectId, Validators.required],
      assigneeId: [initial.assigneeId],
      priority: [initial.priority, Validators.required],
      status: [initial.status, Validators.required],
      dueDate: [initial.dueDate],
    });
  }

  private canManage(project: Project): boolean {
    const user = this.auth.currentUser();
    if (!user || project.status === 'ARCHIVED') {
      return false;
    }
    return user.role === 'ADMIN' || (user.role === 'PROJECT_MANAGER' && project.owner.id === user.id);
  }
}
