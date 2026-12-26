import { DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, OnInit, inject, input, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatIconModule } from '@angular/material/icon';
import { MatMenuModule } from '@angular/material/menu';
import { MatTableModule } from '@angular/material/table';
import { MatTooltipModule } from '@angular/material/tooltip';
import { Task, TaskFilter, TaskPriority, TaskStatus } from '../../../core/models/task.model';
import { AuthService } from '../../../core/services/auth.service';
import { NotifyService, extractErrorMessage } from '../../../core/services/notify.service';
import { TaskService } from '../../../core/services/task.service';
import { ConfirmDialogComponent } from '../../../shared/components/confirm-dialog.component';
import { EmptyStateComponent } from '../../../shared/components/empty-state.component';
import { LoadingStateComponent } from '../../../shared/components/loading-state.component';
import { PageHeaderComponent } from '../../../shared/components/page-header.component';
import { UserAvatarComponent } from '../../../shared/components/user-avatar.component';
import { TaskFiltersComponent } from '../task-filters/task-filters.component';
import { TaskFormDialogComponent } from '../task-form-dialog/task-form-dialog.component';

@Component({
  selector: 'app-task-list',
  imports: [
    DatePipe, MatTableModule, MatButtonModule, MatIconModule, MatMenuModule, MatTooltipModule,
    PageHeaderComponent, LoadingStateComponent, EmptyStateComponent, UserAvatarComponent, TaskFiltersComponent,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './task-list.component.html',
  styleUrl: './task-list.component.scss',
})
export class TaskListComponent implements OnInit {
  private readonly taskService = inject(TaskService);
  private readonly dialog = inject(MatDialog);
  private readonly notify = inject(NotifyService);
  readonly auth = inject(AuthService);

  /** Paramètre de requête ?projectId= (lien depuis le détail d'un projet). */
  readonly projectId = input<string>();

  readonly tasks = signal<Task[]>([]);
  readonly loading = signal(true);
  readonly error = signal<string | null>(null);
  readonly columns = ['title', 'project', 'status', 'priority', 'assignee', 'dueDate', 'actions'];
  readonly statuses: TaskStatus[] = ['TODO', 'IN_PROGRESS', 'REVIEW', 'DONE'];
  private filter: TaskFilter = {};

  initialProjectId(): number | null {
    const value = this.projectId();
    return value ? Number(value) : null;
  }

  ngOnInit(): void {
    this.filter = { projectId: this.initialProjectId() };
    this.load();
  }

  onFilterChange(filter: TaskFilter): void {
    this.filter = filter;
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.error.set(null);
    this.taskService.search(this.filter).subscribe({
      next: (tasks) => {
        this.tasks.set(tasks);
        this.loading.set(false);
      },
      error: (error) => {
        this.loading.set(false);
        this.error.set(extractErrorMessage(error, 'Impossible de charger les tâches'));
      },
    });
  }

  create(): void {
    this.dialog.open(TaskFormDialogComponent, { data: { projectId: this.filter.projectId }, width: '640px' })
      .afterClosed().subscribe((task?: Task) => {
        if (task) {
          this.notify.success('Tâche créée');
          this.load();
        }
      });
  }

  edit(task: Task): void {
    this.dialog.open(TaskFormDialogComponent, { data: { task }, width: '640px' })
      .afterClosed().subscribe((updated?: Task) => {
        if (updated) {
          this.notify.success('Tâche mise à jour');
          this.load();
        }
      });
  }

  changeStatus(task: Task, status: TaskStatus): void {
    this.taskService.changeStatus(task.id, status).subscribe({
      next: (updated) => {
        this.tasks.update((tasks) => tasks.map((item) => (item.id === updated.id ? updated : item)));
        this.notify.success(`Statut : ${this.statusLabel(status)}`);
      },
      error: (error) => this.notify.httpError(error),
    });
  }

  remove(task: Task): void {
    this.dialog.open(ConfirmDialogComponent, {
      data: { title: 'Supprimer la tâche', message: `Supprimer « ${task.title} » ?`, confirmLabel: 'Supprimer', danger: true },
      width: '420px',
    }).afterClosed().subscribe((confirmed) => {
      if (!confirmed) {
        return;
      }
      this.taskService.delete(task.id).subscribe({
        next: () => {
          this.tasks.update((tasks) => tasks.filter((item) => item.id !== task.id));
          this.notify.success('Tâche supprimée');
        },
        error: (error) => this.notify.httpError(error),
      });
    });
  }

  canEditStatus(task: Task): boolean {
    const user = this.auth.currentUser();
    return !!user && (this.auth.canManageProjects() || task.assignee?.id === user.id);
  }

  statusLabel(status: TaskStatus): string {
    switch (status) {
      case 'TODO':
        return 'À faire';
      case 'IN_PROGRESS':
        return 'En cours';
      case 'REVIEW':
        return 'En revue';
      case 'DONE':
        return 'Terminée';
      default:
        return status;
    }
  }

  priorityLabel(priority: TaskPriority): string {
    switch (priority) {
      case 'LOW':
        return 'Basse';
      case 'MEDIUM':
        return 'Moyenne';
      case 'HIGH':
        return 'Haute';
      case 'URGENT':
        return 'Urgente';
      default:
        return priority;
    }
  }
}
