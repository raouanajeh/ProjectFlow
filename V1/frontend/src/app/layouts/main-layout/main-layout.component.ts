import { BreakpointObserver } from '@angular/cdk/layout';
import { DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, OnInit, computed, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { MatBadgeModule } from '@angular/material/badge';
import { MatButtonModule } from '@angular/material/button';
import { MatDividerModule } from '@angular/material/divider';
import { MatIconModule } from '@angular/material/icon';
import { MatMenuModule } from '@angular/material/menu';
import { MatSidenavModule } from '@angular/material/sidenav';
import { MatToolbarModule } from '@angular/material/toolbar';
import { MatTooltipModule } from '@angular/material/tooltip';
import { NavigationEnd, Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { filter, map } from 'rxjs';
import { AppNotification } from '../../core/models/notification.model';
import { Role } from '../../core/models/user.model';
import { AuthService } from '../../core/services/auth.service';
import { NotificationService } from '../../core/services/notification.service';
import { UserAvatarComponent } from '../../shared/components/user-avatar.component';

interface NavItem {
  label: string;
  icon: string;
  link: string;
  roles?: Role[];
}

const NAV_ITEMS: NavItem[] = [
  { label: 'Tableau de bord', icon: 'space_dashboard', link: '/dashboard' },
  { label: 'Projets', icon: 'folder_open', link: '/projects' },
  { label: 'Tâches', icon: 'task_alt', link: '/tasks' },
  { label: 'Kanban', icon: 'view_kanban', link: '/kanban' },
  { label: 'Équipe', icon: 'group', link: '/team', roles: ['ADMIN', 'PROJECT_MANAGER'] },
];

const ROLE_LABELS: Record<Role, string> = {
  ADMIN: 'Administrateur',
  PROJECT_MANAGER: 'Chef de projet',
  TEAM_MEMBER: "Membre d'équipe",
};

/** Mise en page principale : barre latérale, barre supérieure, notifications. */
@Component({
  selector: 'app-main-layout',
  imports: [
    RouterOutlet, RouterLink, RouterLinkActive, DatePipe, MatSidenavModule, MatToolbarModule,
    MatIconModule, MatButtonModule, MatMenuModule, MatBadgeModule, MatDividerModule, MatTooltipModule,
    UserAvatarComponent,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './main-layout.component.html',
  styleUrl: './main-layout.component.scss',
})
export class MainLayoutComponent implements OnInit {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  readonly notificationService = inject(NotificationService);

  readonly user = this.auth.currentUser;
  readonly isMobile = toSignal(
    inject(BreakpointObserver).observe('(max-width: 960px)').pipe(map((state) => state.matches)),
    { initialValue: false },
  );
  readonly navItems = computed(() =>
    NAV_ITEMS.filter((item) => !item.roles || this.auth.hasAnyRole(item.roles)),
  );
  readonly roleLabel = computed(() => {
    const role = this.user()?.role;
    return role ? ROLE_LABELS[role] : '';
  });
  readonly notifications = signal<AppNotification[]>([]);
  readonly sidenavOpened = signal(true);

  ngOnInit(): void {
    this.notificationService.refreshUnreadCount();
    this.router.events
      .pipe(filter((event) => event instanceof NavigationEnd))
      .subscribe(() => {
        if (this.isMobile()) {
          this.sidenavOpened.set(false);
        }
        this.notificationService.refreshUnreadCount();
      });
  }

  toggleSidenav(): void {
    this.sidenavOpened.update((opened) => !opened);
  }

  loadNotifications(): void {
    this.notificationService.list().subscribe((items) => this.notifications.set(items));
  }

  markAsRead(notification: AppNotification): void {
    if (notification.read) {
      return;
    }
    this.notificationService.markAsRead(notification.id).subscribe((updated) =>
      this.notifications.update((items) => items.map((item) => (item.id === updated.id ? updated : item))),
    );
  }

  markAllAsRead(): void {
    this.notificationService.markAllAsRead().subscribe(() =>
      this.notifications.update((items) => items.map((item) => ({ ...item, read: true }))),
    );
  }

  logout(): void {
    this.auth.logout();
  }
}
