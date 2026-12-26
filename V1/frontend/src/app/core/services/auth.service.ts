import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { Observable, tap } from 'rxjs';
import { API_URL } from '../api.config';
import { AuthResponse, LoginRequest, RegisterRequest } from '../models/auth.model';
import { Role, User } from '../models/user.model';
import { TokenStorageService } from './token-storage.service';

/** Authentification : connexion, inscription, déconnexion et état de l'utilisateur connecté. */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);
  private readonly storage = inject(TokenStorageService);

  private readonly userSignal = signal<User | null>(this.storage.getUser());

  readonly currentUser = this.userSignal.asReadonly();
  readonly isAuthenticated = computed(() => this.userSignal() !== null);
  readonly isAdmin = computed(() => this.userSignal()?.role === 'ADMIN');
  readonly canManageProjects = computed(() => {
    const role = this.userSignal()?.role;
    return role === 'ADMIN' || role === 'PROJECT_MANAGER';
  });

  login(request: LoginRequest): Observable<AuthResponse> {
    return this.http
      .post<AuthResponse>(`${API_URL}/auth/login`, request)
      .pipe(tap((response) => this.storeSession(response)));
  }

  register(request: RegisterRequest): Observable<AuthResponse> {
    return this.http
      .post<AuthResponse>(`${API_URL}/auth/register`, request)
      .pipe(tap((response) => this.storeSession(response)));
  }

  refreshCurrentUser(): Observable<User> {
    return this.http.get<User>(`${API_URL}/auth/me`).pipe(tap((user) => this.updateUser(user)));
  }

  updateUser(user: User): void {
    this.storage.saveUser(user);
    this.userSignal.set(user);
  }

  logout(): void {
    this.storage.clear();
    this.userSignal.set(null);
    this.router.navigate(['/login']);
  }

  getToken(): string | null {
    return this.storage.getToken();
  }

  hasAnyRole(roles: Role[]): boolean {
    const role = this.userSignal()?.role;
    return role !== undefined && roles.includes(role);
  }

  private storeSession(response: AuthResponse): void {
    this.storage.save(response.token, response.expiresIn, response.user);
    this.userSignal.set(response.user);
  }
}
