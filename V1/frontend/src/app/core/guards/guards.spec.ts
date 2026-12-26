import { TestBed } from '@angular/core/testing';
import { ActivatedRouteSnapshot, Router, RouterStateSnapshot, UrlTree, provideRouter } from '@angular/router';
import { AuthService } from '../services/auth.service';
import { authGuard, guestGuard } from './auth.guard';
import { roleGuard } from './role.guard';

describe('guards', () => {
  let authenticated = false;
  let roles: string[] = [];

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        {
          provide: AuthService,
          useValue: {
            isAuthenticated: () => authenticated,
            hasAnyRole: (allowed: string[]) => allowed.some((role) => roles.includes(role)),
          },
        },
      ],
    });
  });

  const run = (guard: typeof authGuard, data: Record<string, unknown> = {}) =>
    TestBed.runInInjectionContext(() =>
      guard({ data } as unknown as ActivatedRouteSnapshot, { url: '/projects' } as RouterStateSnapshot),
    );

  it('authGuard redirige vers /login avec returnUrl', () => {
    authenticated = false;
    const result = run(authGuard) as UrlTree;
    expect(TestBed.inject(Router).serializeUrl(result)).toBe('/login?returnUrl=%2Fprojects');
  });

  it('authGuard laisse passer un utilisateur connecté', () => {
    authenticated = true;
    expect(run(authGuard)).toBe(true);
  });

  it('guestGuard renvoie un utilisateur connecté vers le tableau de bord', () => {
    authenticated = true;
    expect(TestBed.inject(Router).serializeUrl(run(guestGuard) as UrlTree)).toBe('/dashboard');
  });

  it('roleGuard refuse un rôle non autorisé', () => {
    roles = ['TEAM_MEMBER'];
    const result = run(roleGuard, { roles: ['ADMIN', 'PROJECT_MANAGER'] });
    expect(result).toBeInstanceOf(UrlTree);
    roles = ['ADMIN'];
    expect(run(roleGuard, { roles: ['ADMIN', 'PROJECT_MANAGER'] })).toBe(true);
  });
});
