import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatDatepickerModule } from '@angular/material/datepicker';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { Project, ProjectStatus } from '../../../core/models/project.model';
import { extractErrorMessage } from '../../../core/services/notify.service';
import { ProjectService } from '../../../core/services/project.service';
import { dateRangeValidator, fromIsoDate, toIsoDate } from '../../../shared/utils/validators';

@Component({
  selector: 'app-project-form-dialog',
  imports: [ReactiveFormsModule, MatDialogModule, MatFormFieldModule, MatInputModule, MatDatepickerModule, MatSelectModule, MatButtonModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './project-form-dialog.component.html',
})
export class ProjectFormDialogComponent {
  private readonly projectService = inject(ProjectService);
  private readonly dialogRef = inject(MatDialogRef<ProjectFormDialogComponent, Project>);
  readonly project = inject<Project | null>(MAT_DIALOG_DATA);

  readonly saving = signal(false);
  readonly errorMessage = signal<string | null>(null);
  readonly statuses: { value: ProjectStatus; label: string }[] = [
    { value: 'ACTIVE', label: 'Actif' },
    { value: 'ON_HOLD', label: 'En pause' },
    { value: 'COMPLETED', label: 'Terminé' },
  ];

  readonly form = inject(FormBuilder).group(
    {
      name: [this.project?.name ?? '', [Validators.required, Validators.maxLength(120)]],
      description: [this.project?.description ?? '', Validators.maxLength(2000)],
      startDate: [fromIsoDate(this.project?.startDate) ?? new Date(), Validators.required],
      deadline: [fromIsoDate(this.project?.deadline), Validators.required],
      status: [(this.project?.status ?? 'ACTIVE') as ProjectStatus],
    },
    { validators: dateRangeValidator('startDate', 'deadline') },
  );

  save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const value = this.form.getRawValue();
    const request = {
      name: value.name ?? '',
      description: value.description,
      startDate: toIsoDate(value.startDate) ?? '',
      deadline: toIsoDate(value.deadline) ?? '',
      status: value.status,
    };
    this.saving.set(true);
    const call = this.project
      ? this.projectService.update(this.project.id, request)
      : this.projectService.create(request);
    call.subscribe({
      next: (project) => this.dialogRef.close(project),
      error: (error) => {
        this.saving.set(false);
        this.errorMessage.set(extractErrorMessage(error, "Impossible d'enregistrer le projet"));
      },
    });
  }
}
