import { DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, OnInit, computed, inject, input, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatIconModule } from '@angular/material/icon';
import { MatMenuModule } from '@angular/material/menu';
import { MatTooltipModule } from '@angular/material/tooltip';
import { Router, RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { Project } from '../../../core/models/project.model';
import { Task, TaskPriority, TaskStatus } from '../../../core/models/task.model';
import { AuthService } from '../../../core/services/auth.service';
import { NotifyService, extractErrorMessage } from '../../../core/services/notify.service';
import { ProjectService } from '../../../core/services/project.service';
import { TaskService } from '../../../core/services/task.service';
import { ConfirmDialogComponent } from '../../../shared/components/confirm-dialog.component';
import { EmptyStateComponent } from '../../../shared/components/empty-state.component';
import { LoadingStateComponent } from '../../../shared/components/loading-state.component';
import { UserAvatarComponent } from '../../../shared/components/user-avatar.component';
import { TaskFormDialogComponent } from '../../tasks/task-form-dialog/task-form-dialog.component';
import { AddMemberDialogComponent } from '../add-member-dialog/add-member-dialog.component';
import { ProjectFormDialogComponent } from '../project-form-dialog/project-form-dialog.component';

@Component({
  selector: 'app-project-detail',
  imports: [
    DatePipe, RouterLink, MatButtonModule, MatIconModule, MatMenuModule, MatTooltipModule,
    LoadingStateComponent, EmptyStateComponent, UserAvatarComponent,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './project-detail.component.html',
  styleUrl: './project-detail.component.scss',
})
export class ProjectDetailComponent implements OnInit {
  private readonly projectService = inject(ProjectService);
  private readonly taskService = inject(TaskService);
  private readonly dialog = inject(MatDialog);
  private readonly notify = inject(NotifyService);
  private readonly router = inject(Router);
  private readonly auth = inject(AuthService);

  readonly id = input.required<string>();
  readonly project = signal<Project | null>(null);
  readonly tasks = signal<Task[]>([]);
  readonly loading = signal(true);
  readonly error = signal<string | null>(null);

  readonly canManage = computed(() => {
    const project = this.project();
    const user = this.auth.currentUser();
    if (!project || !user) {
      return false;
    }
    return user.role === 'ADMIN' || (user.role === 'PROJECT_MANAGER' && project.owner.id === user.id);
  });

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    const projectId = Number(this.id());
    this.loading.set(true);
    forkJoin({
      project: this.projectService.get(projectId),
      tasks: this.taskService.search({ projectId }),
    }).subscribe({
      next: ({ project, tasks }) => {
        this.project.set(project);
        this.tasks.set(tasks);
        this.loading.set(false);
      },
      error: (error) => {
        this.loading.set(false);
        this.error.set(extractErrorMessage(error, 'Projet introuvable'));
      },
    });
  }

  edit(project: Project): void {
    this.dialog.open(ProjectFormDialogComponent, { data: project, width: '560px' }).afterClosed()
      .subscribe((updated?: Project) => {
        if (updated) {
          this.project.set(updated);
          this.notify.success('Projet mis à jour');
        }
      });
  }

  archive(project: Project): void {
    this.confirm('Archiver le projet', `Le projet « ${project.name} » passera en lecture seule.`, 'Archiver')
      .subscribe((confirmed) => {
        if (!confirmed) {
          return;
        }
        this.projectService.archive(project.id).subscribe({
          next: (updated) => {
            this.project.set(updated);
            this.notify.success('Projet archivé');
          },
          error: (error) => this.notify.httpError(error),
        });
      });
  }

  remove(project: Project): void {
    this.confirm('Supprimer le projet', `Le projet « ${project.name} » et toutes ses tâches seront supprimés définitivement.`, 'Supprimer', true)
      .subscribe((confirmed) => {
        if (!confirmed) {
          return;
        }
        this.projectService.delete(project.id).subscribe({
          next: () => {
            this.notify.success('Projet supprimé');
            this.router.navigate(['/projects']);
          },
          error: (error) => this.notify.httpError(error),
        });
      });
  }

  addMember(project: Project): void {
    this.dialog.open(AddMemberDialogComponent, { data: project, width: '480px' }).afterClosed()
      .subscribe((member) => {
        if (member) {
          this.notify.success(`${member.fullName} a été ajouté au projet`);
          this.load();
        }
      });
  }

  removeMember(project: Project, userId: number, name: string): void {
    this.confirm('Retirer le membre', `${name} sera retiré du projet et ses tâches seront désaffectées.`, 'Retirer', true)
      .subscribe((confirmed) => {
        if (!confirmed) {
          return;
        }
        this.projectService.removeMember(project.id, userId).subscribe({
          next: () => {
            this.notify.success('Membre retiré');
            this.load();
          },
          error: (error) => this.notify.httpError(error),
        });
      });
  }

  createTask(project: Project): void {
    this.dialog.open(TaskFormDialogComponent, { data: { projectId: project.id }, width: '640px' }).afterClosed()
      .subscribe((task?: Task) => {
        if (task) {
          this.notify.success('Tâche créée');
          this.load();
        }
      });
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

  projectStatusLabel(status: string): string {
    switch (status) {
      case 'ACTIVE':
        return 'Actif';
      case 'ON_HOLD':
        return 'En pause';
      case 'COMPLETED':
        return 'Terminé';
      case 'ARCHIVED':
        return 'Archivé';
      default:
        return status;
    }
  }

  private confirm(title: string, message: string, confirmLabel: string, danger = false) {
    return this.dialog
      .open(ConfirmDialogComponent, { data: { title, message, confirmLabel, danger }, width: '420px' })
      .afterClosed();
  }
}
