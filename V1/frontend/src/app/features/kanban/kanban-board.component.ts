import { CdkDrag, CdkDragDrop, CdkDropList, CdkDropListGroup, transferArrayItem } from '@angular/cdk/drag-drop';
import { DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, OnInit, computed, inject, input, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatIconModule } from '@angular/material/icon';
import { MatTooltipModule } from '@angular/material/tooltip';
import { Task, TaskFilter, TaskPriority, TaskStatus } from '../../core/models/task.model';
import { AuthService } from '../../core/services/auth.service';
import { NotifyService, extractErrorMessage } from '../../core/services/notify.service';
import { TaskService } from '../../core/services/task.service';
import { LoadingStateComponent } from '../../shared/components/loading-state.component';
import { PageHeaderComponent } from '../../shared/components/page-header.component';
import { UserAvatarComponent } from '../../shared/components/user-avatar.component';
import { TaskFiltersComponent } from '../tasks/task-filters/task-filters.component';
import { TaskFormDialogComponent } from '../tasks/task-form-dialog/task-form-dialog.component';

interface KanbanColumn {
  status: TaskStatus;
  title: string;
  icon: string;
}

@Component({
  selector: 'app-kanban-board',
  imports: [
    DatePipe, CdkDropListGroup, CdkDropList, CdkDrag, MatIconModule, MatButtonModule, MatTooltipModule,
    PageHeaderComponent, LoadingStateComponent, UserAvatarComponent, TaskFiltersComponent,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './kanban-board.component.html',
  styleUrl: './kanban-board.component.scss',
})
export class KanbanBoardComponent implements OnInit {
  private readonly taskService = inject(TaskService);
  private readonly notify = inject(NotifyService);
  private readonly dialog = inject(MatDialog);
  readonly auth = inject(AuthService);

  readonly projectId = input<string>();
  readonly loading = signal(true);
  readonly error = signal<string | null>(null);
  readonly board = signal<Record<TaskStatus, Task[]>>({ TODO: [], IN_PROGRESS: [], REVIEW: [], DONE: [] });
  readonly total = computed(() => Object.values(this.board()).reduce((sum, list) => sum + list.length, 0));

  readonly columns: KanbanColumn[] = [
    { status: 'TODO', title: 'À faire', icon: 'radio_button_unchecked' },
    { status: 'IN_PROGRESS', title: 'En cours', icon: 'pending' },
    { status: 'REVIEW', title: 'En revue', icon: 'rate_review' },
    { status: 'DONE', title: 'Terminées', icon: 'check_circle' },
  ];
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
    this.filter = { ...filter, status: null, dueFrom: null, dueTo: null, overdue: null };
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.taskService.search(this.filter).subscribe({
      next: (tasks) => {
        const board: Record<TaskStatus, Task[]> = { TODO: [], IN_PROGRESS: [], REVIEW: [], DONE: [] };
        tasks.forEach((task) => board[task.status].push(task));
        this.board.set(board);
        this.loading.set(false);
        this.error.set(null);
      },
      error: (error) => {
        this.loading.set(false);
        this.error.set(extractErrorMessage(error, 'Impossible de charger le tableau'));
      },
    });
  }

  drop(event: CdkDragDrop<Task[]>, target: TaskStatus): void {
    if (event.previousContainer === event.container) {
      return;
    }
    const task = event.previousContainer.data[event.previousIndex];
    transferArrayItem(event.previousContainer.data, event.container.data, event.previousIndex, event.currentIndex);
    this.taskService.changeStatus(task.id, target).subscribe({
      next: (updated) => {
        event.container.data[event.currentIndex] = updated;
        this.board.update((board) => ({ ...board }));
      },
      error: (error) => {
        transferArrayItem(event.container.data, event.previousContainer.data, event.currentIndex, event.previousIndex);
        this.board.update((board) => ({ ...board }));
        this.notify.httpError(error, 'Changement de statut refusé');
      },
    });
  }

  canDrag(task: Task): boolean {
    const user = this.auth.currentUser();
    return !!user && (this.auth.canManageProjects() || task.assignee?.id === user.id);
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
