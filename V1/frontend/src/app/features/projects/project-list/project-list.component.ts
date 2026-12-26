import { DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, OnInit, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatButtonToggleModule } from '@angular/material/button-toggle';
import { MatDialog } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { Router } from '@angular/router';
import { debounceTime, distinctUntilChanged } from 'rxjs';
import { Project, ProjectStatus } from '../../../core/models/project.model';
import { AuthService } from '../../../core/services/auth.service';
import { NotifyService, extractErrorMessage } from '../../../core/services/notify.service';
import { ProjectService } from '../../../core/services/project.service';
import { EmptyStateComponent } from '../../../shared/components/empty-state.component';
import { LoadingStateComponent } from '../../../shared/components/loading-state.component';
import { PageHeaderComponent } from '../../../shared/components/page-header.component';
import { UserAvatarComponent } from '../../../shared/components/user-avatar.component';
import { ProjectFormDialogComponent } from '../project-form-dialog/project-form-dialog.component';

const SEARCH_DEBOUNCE_MS = 300;

@Component({
  selector: 'app-project-list',
  imports: [
    DatePipe, ReactiveFormsModule, MatButtonModule, MatButtonToggleModule, MatFormFieldModule, MatInputModule,
    MatIconModule, PageHeaderComponent, LoadingStateComponent, EmptyStateComponent, UserAvatarComponent,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './project-list.component.html',
  styleUrl: './project-list.component.scss',
})
export class ProjectListComponent implements OnInit {
  private readonly projectService = inject(ProjectService);
  private readonly dialog = inject(MatDialog);
  private readonly notify = inject(NotifyService);
  private readonly router = inject(Router);
  readonly auth = inject(AuthService);

  readonly projects = signal<Project[]>([]);
  readonly loading = signal(true);
  readonly error = signal<string | null>(null);
  readonly searchControl = new FormControl('', { nonNullable: true });
  readonly statusFilter = signal<ProjectStatus | ''>('');

  constructor() {
    this.searchControl.valueChanges
      .pipe(debounceTime(SEARCH_DEBOUNCE_MS), distinctUntilChanged(), takeUntilDestroyed())
      .subscribe(() => this.load());
  }

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.error.set(null);
    this.projectService.list(this.searchControl.value, this.statusFilter() || null).subscribe({
      next: (projects) => {
        this.projects.set(projects);
        this.loading.set(false);
      },
      error: (error) => {
        this.loading.set(false);
        this.error.set(extractErrorMessage(error, 'Impossible de charger les projets'));
      },
    });
  }

  setStatus(status: ProjectStatus | ''): void {
    this.statusFilter.set(status);
    this.load();
  }

  openCreate(): void {
    this.dialog
      .open(ProjectFormDialogComponent, { data: null, width: '560px' })
      .afterClosed()
      .subscribe((project?: Project) => {
        if (project) {
          this.notify.success('Projet créé');
          this.router.navigate(['/projects', project.id]);
        }
      });
  }

  open(project: Project): void {
    this.router.navigate(['/projects', project.id]);
  }

  statusLabel(status: ProjectStatus): string {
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
}
