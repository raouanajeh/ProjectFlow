import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { AuthService } from '../services/auth.service';
import { authInterceptor } from './auth.interceptor';

describe('authInterceptor', () => {
  let http: HttpClient;
  let controller: HttpTestingController;
  let token: string | null;

  beforeEach(() => {
    token = 'abc';
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
        { provide: AuthService, useValue: { getToken: () => token } },
      ],
    });
    http = TestBed.inject(HttpClient);
    controller = TestBed.inject(HttpTestingController);
  });

  it('ajoute l’en-tête Authorization sur les appels /api', () => {
    http.get('/api/projects').subscribe();
    expect(controller.expectOne('/api/projects').request.headers.get('Authorization')).toBe('Bearer abc');
  });

  it('n’ajoute rien sans jeton ou hors API', () => {
    http.get('/assets/logo.svg').subscribe();
    expect(controller.expectOne('/assets/logo.svg').request.headers.has('Authorization')).toBe(false);
    token = null;
    http.get('/api/tasks').subscribe();
    expect(controller.expectOne('/api/tasks').request.headers.has('Authorization')).toBe(false);
  });
});
