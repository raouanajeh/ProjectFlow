import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { Role, User } from '../../../core/models/user.model';
import { extractErrorMessage } from '../../../core/services/notify.service';
import { UserService } from '../../../core/services/user.service';
import { PASSWORD_PATTERN } from '../../../shared/utils/validators';

const MIN_PASSWORD_LENGTH = 8;

/** Création d'un compte par un administrateur. */
@Component({
  selector: 'app-user-form-dialog',
  imports: [ReactiveFormsModule, MatDialogModule, MatFormFieldModule, MatInputModule, MatSelectModule, MatButtonModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <h2 mat-dialog-title>Ajouter un membre à l'équipe</h2>
    <form [formGroup]="form" (ngSubmit)="save()" novalidate>
      <mat-dialog-content>
        @if (errorMessage()) { <p class="overdue" role="alert">{{ errorMessage() }}</p> }
        <div class="form-row">
          <mat-form-field appearance="outline">
            <mat-label>Prénom</mat-label>
            <input matInput formControlName="firstName" />
            @if (form.controls.firstName.hasError('required')) { <mat-error>Obligatoire</mat-error> }
          </mat-form-field>
          <mat-form-field appearance="outline">
            <mat-label>Nom</mat-label>
            <input matInput formControlName="lastName" />
            @if (form.controls.lastName.hasError('required')) { <mat-error>Obligatoire</mat-error> }
          </mat-form-field>
        </div>
        <mat-form-field appearance="outline" class="full-width">
          <mat-label>Email</mat-label>
          <input matInput type="email" formControlName="email" />
          @if (form.controls.email.hasError('email')) { <mat-error>Email invalide</mat-error> }
          @if (form.controls.email.hasError('required')) { <mat-error>Obligatoire</mat-error> }
        </mat-form-field>
        <div class="form-row">
          <mat-form-field appearance="outline">
            <mat-label>Rôle</mat-label>
            <mat-select formControlName="role">
              @for (role of roles; track role.value) {
                <mat-option [value]="role.value">{{ role.label }}</mat-option>
              }
            </mat-select>
          </mat-form-field>
          <mat-form-field appearance="outline">
            <mat-label>Poste</mat-label>
            <input matInput formControlName="jobTitle" />
          </mat-form-field>
        </div>
        <mat-form-field appearance="outline" class="full-width">
          <mat-label>Mot de passe provisoire</mat-label>
          <input matInput type="password" formControlName="password" autocomplete="new-password" />
          <mat-hint>8 caractères minimum, une lettre et un chiffre</mat-hint>
          @if (form.controls.password.invalid) { <mat-error>Mot de passe non conforme</mat-error> }
        </mat-form-field>
      </mat-dialog-content>
      <mat-dialog-actions align="end">
        <button mat-button type="button" mat-dialog-close>Annuler</button>
        <button mat-flat-button type="submit" [disabled]="saving()">Créer le compte</button>
      </mat-dialog-actions>
    </form>
  `,
})
export class UserFormDialogComponent {
  private readonly userService = inject(UserService);
  private readonly dialogRef = inject(MatDialogRef<UserFormDialogComponent, User>);

  readonly saving = signal(false);
  readonly errorMessage = signal<string | null>(null);
  readonly roles: { value: Role; label: string }[] = [
    { value: 'TEAM_MEMBER', label: "Membre d'équipe" },
    { value: 'PROJECT_MANAGER', label: 'Chef de projet' },
    { value: 'ADMIN', label: 'Administrateur' },
  ];

  readonly form = inject(FormBuilder).nonNullable.group({
    firstName: ['', Validators.required],
    lastName: ['', Validators.required],
    email: ['', [Validators.required, Validators.email]],
    role: ['TEAM_MEMBER' as Role, Validators.required],
    jobTitle: [''],
    password: ['', [Validators.required, Validators.minLength(MIN_PASSWORD_LENGTH), Validators.pattern(PASSWORD_PATTERN)]],
  });

  save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.saving.set(true);
    this.userService.create(this.form.getRawValue()).subscribe({
      next: (user) => this.dialogRef.close(user),
      error: (error) => {
        this.saving.set(false);
        this.errorMessage.set(extractErrorMessage(error, 'Création impossible'));
      },
    });
  }
}
