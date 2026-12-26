import { DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { AuthService } from '../../core/services/auth.service';
import { NotifyService } from '../../core/services/notify.service';
import { UserService } from '../../core/services/user.service';
import { PageHeaderComponent } from '../../shared/components/page-header.component';
import { UserAvatarComponent } from '../../shared/components/user-avatar.component';
import { PASSWORD_PATTERN, matchFieldsValidator } from '../../shared/utils/validators';
import { FIELD_LIMITS, PASSWORD_MIN_LENGTH } from '../../shared/utils/constraints';

@Component({
  selector: 'app-profile',
  imports: [DatePipe, ReactiveFormsModule, MatFormFieldModule, MatInputModule, MatButtonModule, PageHeaderComponent, UserAvatarComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './profile.component.html',
  styleUrl: './profile.component.scss',
})
export class ProfileComponent {
  private readonly auth = inject(AuthService);
  private readonly userService = inject(UserService);
  private readonly notify = inject(NotifyService);
  private readonly fb = inject(FormBuilder);

  readonly user = this.auth.currentUser;
  readonly savingProfile = signal(false);
  readonly savingPassword = signal(false);

  readonly profileForm = this.fb.nonNullable.group({
    firstName: [this.user()?.firstName ?? '', [Validators.required, Validators.maxLength(FIELD_LIMITS.personName)]],
    lastName: [this.user()?.lastName ?? '', [Validators.required, Validators.maxLength(FIELD_LIMITS.personName)]],
    jobTitle: [this.user()?.jobTitle ?? ''],
  });

  readonly passwordForm = this.fb.nonNullable.group(
    {
      currentPassword: ['', Validators.required],
      newPassword: ['', [Validators.required, Validators.minLength(PASSWORD_MIN_LENGTH), Validators.pattern(PASSWORD_PATTERN)]],
      confirmPassword: ['', Validators.required],
    },
    { validators: matchFieldsValidator('newPassword', 'confirmPassword') },
  );

  saveProfile(): void {
    if (this.profileForm.invalid) {
      this.profileForm.markAllAsTouched();
      return;
    }
    this.savingProfile.set(true);
    this.userService.updateProfile(this.profileForm.getRawValue()).subscribe({
      next: (user) => {
        this.auth.updateUser(user);
        this.savingProfile.set(false);
        this.notify.success('Profil mis à jour');
      },
      error: (error) => {
        this.savingProfile.set(false);
        this.notify.httpError(error);
      },
    });
  }

  changePassword(): void {
    if (this.passwordForm.invalid) {
      this.passwordForm.markAllAsTouched();
      return;
    }
    const { currentPassword, newPassword } = this.passwordForm.getRawValue();
    this.savingPassword.set(true);
    this.userService.changePassword({ currentPassword, newPassword }).subscribe({
      next: () => {
        this.savingPassword.set(false);
        this.passwordForm.reset();
        this.notify.success('Mot de passe modifié');
      },
      error: (error) => {
        this.savingPassword.set(false);
        this.notify.httpError(error);
      },
    });
  }
}
