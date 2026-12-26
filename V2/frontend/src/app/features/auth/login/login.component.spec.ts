import { HttpErrorResponse } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { provideNoopAnimations } from '@angular/platform-browser/animations';
import { Router, provideRouter } from '@angular/router';
import { of, throwError } from 'rxjs';
import { AuthService } from '../../../core/services/auth.service';
import { LoginComponent } from './login.component';

describe('LoginComponent', () => {
  const auth = { login: jest.fn() };
  let navigate: jest.SpyInstance;

  beforeEach(() => {
    jest.clearAllMocks();
    TestBed.configureTestingModule({
      imports: [LoginComponent],
      providers: [
        provideNoopAnimations(),
        { provide: AuthService, useValue: auth },
        provideRouter([]),
      ],
    });
    navigate = jest.spyOn(TestBed.inject(Router), 'navigateByUrl').mockResolvedValue(true);
  });

  it('n’appelle pas l’API si le formulaire est invalide', () => {
    const component = TestBed.createComponent(LoginComponent).componentInstance;
    component.form.setValue({ email: 'pas-un-email', password: '' });
    component.submit();
    expect(auth.login).not.toHaveBeenCalled();
    expect(component.form.controls.email.hasError('email')).toBe(true);
    expect(component.form.controls.password.touched).toBe(true);
  });

  it('redirige vers le tableau de bord après connexion', () => {
    auth.login.mockReturnValue(of({}));
    const component = TestBed.createComponent(LoginComponent).componentInstance;
    component.form.setValue({ email: 'sana@test.tn', password: 'Secret123' });
    component.submit();
    expect(auth.login).toHaveBeenCalledWith({ email: 'sana@test.tn', password: 'Secret123' });
    expect(navigate).toHaveBeenCalledWith('/dashboard');
  });

  it('affiche le message d’erreur renvoyé par l’API', () => {
    auth.login.mockReturnValue(
      throwError(() => new HttpErrorResponse({ status: 401, error: { message: 'Email ou mot de passe incorrect' } })),
    );
    const fixture = TestBed.createComponent(LoginComponent);
    const component = fixture.componentInstance;
    component.form.setValue({ email: 'sana@test.tn', password: 'Mauvais1' });
    component.submit();
    fixture.detectChanges();
    expect(component.errorMessage()).toBe('Email ou mot de passe incorrect');
    expect(fixture.nativeElement.querySelector('[role="alert"]').textContent).toContain('incorrect');
    expect(component.loading()).toBe(false);
  });
});
