import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { AuthResponse } from '../models/auth.model';
import { AuthService } from './auth.service';

const RESPONSE: AuthResponse = {
  token: 'jwt-token',
  tokenType: 'Bearer',
  expiresIn: 3600,
  user: {
    id: 1, firstName: 'Sana', lastName: 'Trabelsi', fullName: 'Sana Trabelsi', email: 'sana@test.tn',
    role: 'PROJECT_MANAGER', jobTitle: null, active: true, createdAt: '2026-12-01T10:00:00',
  },
};

describe('AuthService', () => {
  let service: AuthService;
  let http: HttpTestingController;
  const router = { navigate: jest.fn() };

  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), { provide: Router, useValue: router }],
    });
    service = TestBed.inject(AuthService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('stocke le jeton et l’utilisateur après connexion', () => {
    service.login({ email: 'sana@test.tn', password: 'Secret123' }).subscribe();
    const request = http.expectOne('/api/auth/login');
    expect(request.request.method).toBe('POST');
    request.flush(RESPONSE);

    expect(service.isAuthenticated()).toBe(true);
    expect(service.getToken()).toBe('jwt-token');
    expect(service.canManageProjects()).toBe(true);
    expect(service.isAdmin()).toBe(false);
    expect(service.hasAnyRole(['PROJECT_MANAGER'])).toBe(true);
  });

  it('efface la session et redirige à la déconnexion', () => {
    service.login({ email: 'sana@test.tn', password: 'Secret123' }).subscribe();
    http.expectOne('/api/auth/login').flush(RESPONSE);

    service.logout();

    expect(service.isAuthenticated()).toBe(false);
    expect(service.getToken()).toBeNull();
    expect(router.navigate).toHaveBeenCalledWith(['/login']);
  });

  it('ignore un jeton expiré', () => {
    localStorage.setItem('projectflow.token', 'ancien');
    localStorage.setItem('projectflow.expiresAt', String(Date.now() - 1000));
    expect(service.getToken()).toBeNull();
  });
});
