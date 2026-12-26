import { ChangeDetectionStrategy, Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormControl, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatSelectModule } from '@angular/material/select';
import { Member, Project } from '../../../core/models/project.model';
import { User } from '../../../core/models/user.model';
import { extractErrorMessage } from '../../../core/services/notify.service';
import { ProjectService } from '../../../core/services/project.service';
import { UserService } from '../../../core/services/user.service';

@Component({
  selector: 'app-add-member-dialog',
  imports: [ReactiveFormsModule, MatDialogModule, MatFormFieldModule, MatSelectModule, MatButtonModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <h2 mat-dialog-title>Ajouter un membre</h2>
    <mat-dialog-content>
      @if (errorMessage()) { <p class="overdue" role="alert">{{ errorMessage() }}</p> }
      @if (candidates().length === 0 && !loading()) {
        <p class="muted">Tous les utilisateurs actifs sont déjà membres de ce projet.</p>
      } @else {
        <mat-form-field appearance="outline" class="full-width">
          <mat-label>Utilisateur</mat-label>
          <mat-select [formControl]="userControl">
            @for (user of candidates(); track user.id) {
              <mat-option [value]="user.id">{{ user.fullName }} — {{ user.jobTitle ?? user.email }}</mat-option>
            }
          </mat-select>
          @if (userControl.hasError('required')) { <mat-error>Choisissez un utilisateur</mat-error> }
        </mat-form-field>
      }
    </mat-dialog-content>
    <mat-dialog-actions align="end">
      <button mat-button mat-dialog-close>Annuler</button>
      <button mat-flat-button (click)="add()" [disabled]="saving() || candidates().length === 0">Ajouter</button>
    </mat-dialog-actions>
  `,
})
export class AddMemberDialogComponent implements OnInit {
  private readonly userService = inject(UserService);
  private readonly projectService = inject(ProjectService);
  private readonly dialogRef = inject(MatDialogRef<AddMemberDialogComponent, Member>);
  readonly project = inject<Project>(MAT_DIALOG_DATA);

  private readonly users = signal<User[]>([]);
  readonly loading = signal(true);
  readonly saving = signal(false);
  readonly errorMessage = signal<string | null>(null);
  readonly userControl = new FormControl<number | null>(null, Validators.required);

  readonly candidates = computed(() => {
    const memberIds = new Set(this.project.members.map((member) => member.userId));
    return this.users().filter(
      (user) => user.active && !memberIds.has(user.id) && user.id !== this.project.owner.id,
    );
  });

  ngOnInit(): void {
    this.userService.list().subscribe({
      next: (users) => {
        this.users.set(users);
        this.loading.set(false);
      },
      error: (error) => {
        this.loading.set(false);
        this.errorMessage.set(extractErrorMessage(error));
      },
    });
  }

  add(): void {
    const userId = this.userControl.value;
    if (userId === null) {
      this.userControl.markAsTouched();
      return;
    }
    this.saving.set(true);
    this.projectService.addMember(this.project.id, userId).subscribe({
      next: (member) => this.dialogRef.close(member),
      error: (error) => {
        this.saving.set(false);
        this.errorMessage.set(extractErrorMessage(error, "Impossible d'ajouter le membre"));
      },
    });
  }
}
