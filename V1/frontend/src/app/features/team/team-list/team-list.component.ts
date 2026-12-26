import { ChangeDetectionStrategy, Component, OnInit, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatMenuModule } from '@angular/material/menu';
import { MatSlideToggleModule } from '@angular/material/slide-toggle';
import { MatTableModule } from '@angular/material/table';
import { debounceTime } from 'rxjs';
import { Role, User } from '../../../core/models/user.model';
import { AuthService } from '../../../core/services/auth.service';
import { NotifyService, extractErrorMessage } from '../../../core/services/notify.service';
import { UserService } from '../../../core/services/user.service';
import { EmptyStateComponent } from '../../../shared/components/empty-state.component';
import { LoadingStateComponent } from '../../../shared/components/loading-state.component';
import { PageHeaderComponent } from '../../../shared/components/page-header.component';
import { UserAvatarComponent } from '../../../shared/components/user-avatar.component';
import { MemberTasksDialogComponent } from '../member-tasks-dialog/member-tasks-dialog.component';
import { UserFormDialogComponent } from '../user-form-dialog/user-form-dialog.component';

const SEARCH_DEBOUNCE_MS = 300;

@Component({
  selector: 'app-team-list',
  imports: [
    ReactiveFormsModule, MatTableModule, MatButtonModule, MatIconModule, MatMenuModule, MatFormFieldModule,
    MatInputModule, MatSlideToggleModule, PageHeaderComponent, LoadingStateComponent, EmptyStateComponent,
    UserAvatarComponent,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './team-list.component.html',
  styleUrl: './team-list.component.scss',
})
export class TeamListComponent implements OnInit {
  private readonly userService = inject(UserService);
  private readonly dialog = inject(MatDialog);
  private readonly notify = inject(NotifyService);
  readonly auth = inject(AuthService);

  readonly users = signal<User[]>([]);
  readonly loading = signal(true);
  readonly error = signal<string | null>(null);
  readonly searchControl = new FormControl('', { nonNullable: true });
  readonly columns = ['name', 'role', 'jobTitle', 'status', 'actions'];
  readonly roles: { value: Role; label: string }[] = [
    { value: 'ADMIN', label: 'Administrateur' },
    { value: 'PROJECT_MANAGER', label: 'Chef de projet' },
    { value: 'TEAM_MEMBER', label: "Membre d'équipe" },
  ];

  constructor() {
    this.searchControl.valueChanges
      .pipe(debounceTime(SEARCH_DEBOUNCE_MS), takeUntilDestroyed())
      .subscribe(() => this.load());
  }

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.userService.list(this.searchControl.value).subscribe({
      next: (users) => {
        this.users.set(users);
        this.loading.set(false);
        this.error.set(null);
      },
      error: (error) => {
        this.loading.set(false);
        this.error.set(extractErrorMessage(error, "Impossible de charger l'équipe"));
      },
    });
  }

  roleLabel(role: Role): string {
    return this.roles.find((item) => item.value === role)?.label ?? role;
  }

  isSelf(user: User): boolean {
    return this.auth.currentUser()?.id === user.id;
  }

  create(): void {
    this.dialog.open(UserFormDialogComponent, { width: '560px' }).afterClosed().subscribe((user?: User) => {
      if (user) {
        this.notify.success(`Compte créé pour ${user.fullName}`);
        this.load();
      }
    });
  }

  showTasks(user: User): void {
    this.dialog.open(MemberTasksDialogComponent, { data: user, width: '720px' });
  }

  changeRole(user: User, role: Role): void {
    this.userService.updateRole(user.id, role).subscribe({
      next: (updated) => {
        this.replace(updated);
        this.notify.success(`${updated.fullName} est maintenant ${this.roleLabel(role)}`);
      },
      error: (error) => this.notify.httpError(error),
    });
  }

  toggleActive(user: User): void {
    this.userService.updateStatus(user.id, !user.active).subscribe({
      next: (updated) => {
        this.replace(updated);
        this.notify.success(updated.active ? 'Compte activé' : 'Compte désactivé');
      },
      error: (error) => this.notify.httpError(error),
    });
  }

  private replace(updated: User): void {
    this.users.update((users) => users.map((user) => (user.id === updated.id ? updated : user)));
  }
}
