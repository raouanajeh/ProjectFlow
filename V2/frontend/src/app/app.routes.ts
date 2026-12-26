import { Routes } from '@angular/router';
import { authGuard, guestGuard } from './core/guards/auth.guard';
import { roleGuard } from './core/guards/role.guard';
import { AuthLayoutComponent } from './layouts/auth-layout/auth-layout.component';
import { MainLayoutComponent } from './layouts/main-layout/main-layout.component';

export const routes: Routes = [
  {
    path: '',
    component: AuthLayoutComponent,
    canActivate: [guestGuard],
    children: [
      // Sans cette redirection, l'URL racine « / » active ce gabarit sans enfant : panneau gauche affiché, formulaire absent.
      { path: '', pathMatch: 'full', redirectTo: 'login' },
      { path: 'login', loadComponent: () => import('./features/auth/login/login.component').then((m) => m.LoginComponent), title: 'Connexion · ProjectFlow' },
      { path: 'register', loadComponent: () => import('./features/auth/register/register.component').then((m) => m.RegisterComponent), title: 'Inscription · ProjectFlow' },
    ],
  },
  {
    path: '',
    component: MainLayoutComponent,
    canActivate: [authGuard],
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'dashboard' },
      { path: 'dashboard', loadComponent: () => import('./features/dashboard/dashboard.component').then((m) => m.DashboardComponent), title: 'Tableau de bord · ProjectFlow' },
      { path: 'projects', loadComponent: () => import('./features/projects/project-list/project-list.component').then((m) => m.ProjectListComponent), title: 'Projets · ProjectFlow' },
      { path: 'projects/:id', loadComponent: () => import('./features/projects/project-detail/project-detail.component').then((m) => m.ProjectDetailComponent), title: 'Projet · ProjectFlow' },
      { path: 'tasks', loadComponent: () => import('./features/tasks/task-list/task-list.component').then((m) => m.TaskListComponent), title: 'Tâches · ProjectFlow' },
      { path: 'kanban', loadComponent: () => import('./features/kanban/kanban-board.component').then((m) => m.KanbanBoardComponent), title: 'Kanban · ProjectFlow' },
      {
        path: 'team',
        canActivate: [roleGuard],
        data: { roles: ['ADMIN', 'PROJECT_MANAGER'] },
        loadComponent: () => import('./features/team/team-list/team-list.component').then((m) => m.TeamListComponent),
        title: 'Équipe · ProjectFlow',
      },
      { path: 'profile', loadComponent: () => import('./features/profile/profile.component').then((m) => m.ProfileComponent), title: 'Mon profil · ProjectFlow' },
    ],
  },
  { path: '**', redirectTo: 'dashboard' },
];
