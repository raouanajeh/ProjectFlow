import { TestBed } from '@angular/core/testing';
import { provideNoopAnimations } from '@angular/platform-browser/animations';
import { Router, provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { AuthService } from '../../../core/services/auth.service';
import { RegisterComponent } from './register.component';

describe('RegisterComponent', () => {
  const auth = { register: jest.fn() };

  beforeEach(() => {
    jest.clearAllMocks();
    TestBed.configureTestingModule({
      imports: [RegisterComponent],
      providers: [provideNoopAnimations(), provideRouter([]), { provide: AuthService, useValue: auth }],
    });
  });

  const fill = (component: RegisterComponent, password: string, confirm: string) =>
    component.form.setValue({
      firstName: 'Lina', lastName: 'Saidi', email: 'lina@test.tn', jobTitle: '', password, confirmPassword: confirm,
    });

  it('refuse un mot de passe sans chiffre et une confirmation différente', () => {
    const component = TestBed.createComponent(RegisterComponent).componentInstance;
    fill(component, 'motdepasse', 'autre');
    component.submit();
    expect(component.form.controls.password.hasError('pattern')).toBe(true);
    expect(component.form.controls.confirmPassword.hasError('mismatch')).toBe(true);
    expect(auth.register).not.toHaveBeenCalled();
  });

  it('envoie la demande sans le champ de confirmation', () => {
    auth.register.mockReturnValue(of({}));
    const navigate = jest.spyOn(TestBed.inject(Router), 'navigateByUrl').mockResolvedValue(true);
    const component = TestBed.createComponent(RegisterComponent).componentInstance;
    fill(component, 'Password1', 'Password1');
    component.submit();
    expect(auth.register).toHaveBeenCalledWith({
      firstName: 'Lina', lastName: 'Saidi', email: 'lina@test.tn', password: 'Password1', jobTitle: '',
    });
    expect(navigate).toHaveBeenCalledWith('/dashboard');
  });
});
