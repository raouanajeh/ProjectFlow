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

export interface TaskFormDialogData {
  task?: Task | null;
  projectId?: number | null;
}

interface Option<T> {
  value: T;
  label: string;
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
  readonly data = inject<TaskFormDialogData>(MAT_DIALOG_DATA);
  readonly task = this.data.task ?? null;

  readonly projects = signal<Project[]>([]);
  readonly saving = signal(false);
  readonly errorMessage = signal<string | null>(null);

  readonly priorities: Option<TaskPriority>[] = [
    { value: 'LOW', label: 'Basse' },
    { value: 'MEDIUM', label: 'Moyenne' },
    { value: 'HIGH', label: 'Haute' },
    { value: 'URGENT', label: 'Urgente' },
  ];
  readonly statuses: Option<TaskStatus>[] = [
    { value: 'TODO', label: 'À faire' },
    { value: 'IN_PROGRESS', label: 'En cours' },
    { value: 'REVIEW', label: 'En revue' },
    { value: 'DONE', label: 'Terminée' },
  ];

  readonly form = inject(FormBuilder).group({
    title: [this.task?.title ?? '', [Validators.required, Validators.maxLength(150)]],
    description: [this.task?.description ?? '', Validators.maxLength(4000)],
    projectId: [this.task?.projectId ?? this.data.projectId ?? null, Validators.required],
    assigneeId: [this.task?.assignee?.id ?? null as number | null],
    priority: [(this.task?.priority ?? 'MEDIUM') as TaskPriority, Validators.required],
    status: [(this.task?.status ?? 'TODO') as TaskStatus, Validators.required],
    dueDate: [fromIsoDate(this.task?.dueDate)],
  });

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

  private canManage(project: Project): boolean {
    const user = this.auth.currentUser();
    if (!user || project.status === 'ARCHIVED') {
      return false;
    }
    return user.role === 'ADMIN' || (user.role === 'PROJECT_MANAGER' && project.owner.id === user.id);
  }
}
