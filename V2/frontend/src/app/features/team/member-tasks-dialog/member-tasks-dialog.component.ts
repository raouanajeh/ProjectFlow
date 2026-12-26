import { DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, OnInit, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule } from '@angular/material/dialog';
import { Task } from '../../../core/models/task.model';
import { User } from '../../../core/models/user.model';
import { TaskService } from '../../../core/services/task.service';
import { LoadingStateComponent } from '../../../shared/components/loading-state.component';
import { TaskPriorityLabelPipe, TaskStatusLabelPipe } from '../../../shared/pipes/label.pipes';

/** Tâches affectées à un membre (dans les projets visibles par l'utilisateur connecté). */
@Component({
  selector: 'app-member-tasks-dialog',
  imports: [DatePipe, TaskStatusLabelPipe, TaskPriorityLabelPipe, MatDialogModule, MatButtonModule, LoadingStateComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <h2 mat-dialog-title>Tâches de {{ user.fullName }}</h2>
    <mat-dialog-content>
      @if (loading()) {
        <app-loading-state />
      } @else {
        @for (task of tasks(); track task.id) {
          <div class="row">
            <span class="chip" [class]="'chip status-' + task.status.toLowerCase()">{{ task.status | taskStatusLabel }}</span>
            <div class="title"><strong>{{ task.title }}</strong><small class="muted">{{ task.projectName }}</small></div>
            <span class="chip" [class]="'chip priority-' + task.priority.toLowerCase()">{{ task.priority | taskPriorityLabel }}</span>
            <span [class.overdue]="task.overdue">{{ task.dueDate ? (task.dueDate | date: 'dd/MM/yyyy') : '—' }}</span>
          </div>
        } @empty {
          <p class="muted">Aucune tâche affectée.</p>
        }
      }
    </mat-dialog-content>
    <mat-dialog-actions align="end"><button mat-button mat-dialog-close>Fermer</button></mat-dialog-actions>
  `,
  styles: `
    .row { display: grid; grid-template-columns: 96px 1fr auto 90px; gap: 12px; align-items: center; padding: 8px 0; border-bottom: 1px solid var(--pf-border); }
    .title { display: flex; flex-direction: column; }
  `,
})
export class MemberTasksDialogComponent implements OnInit {
  private readonly taskService = inject(TaskService);
  readonly user = inject<User>(MAT_DIALOG_DATA);
  readonly tasks = signal<Task[]>([]);
  readonly loading = signal(true);

  ngOnInit(): void {
    this.taskService.search({ assigneeId: this.user.id }).subscribe({
      next: (tasks) => {
        this.tasks.set(tasks);
        this.loading.set(false);
      },
      error: () => this.loading.set(false),
    });
  }


}
