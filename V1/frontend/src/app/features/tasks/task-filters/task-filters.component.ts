import { ChangeDetectionStrategy, Component, OnInit, inject, input, output, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatCheckboxModule } from '@angular/material/checkbox';
import { MatDatepickerModule } from '@angular/material/datepicker';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { debounceTime } from 'rxjs';
import { Project } from '../../../core/models/project.model';
import { TaskFilter, TaskPriority, TaskStatus } from '../../../core/models/task.model';
import { User } from '../../../core/models/user.model';
import { ProjectService } from '../../../core/services/project.service';
import { UserService } from '../../../core/services/user.service';
import { toIsoDate } from '../../../shared/utils/validators';

const FILTER_DEBOUNCE_MS = 300;

/** Barre de filtres des tâches (recherche, projet, statut, priorité, membre, échéance). */
@Component({
  selector: 'app-task-filters',
  imports: [
    ReactiveFormsModule, MatFormFieldModule, MatInputModule, MatSelectModule, MatDatepickerModule,
    MatCheckboxModule, MatIconModule, MatButtonModule,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './task-filters.component.html',
  styleUrl: './task-filters.component.scss',
})
export class TaskFiltersComponent implements OnInit {
  private readonly projectService = inject(ProjectService);
  private readonly userService = inject(UserService);

  readonly showStatus = input(true);
  readonly showDates = input(true);
  readonly initialProjectId = input<number | null>(null);
  readonly filterChange = output<TaskFilter>();

  readonly projects = signal<Project[]>([]);
  readonly users = signal<User[]>([]);

  readonly statuses: { value: TaskStatus; label: string }[] = [
    { value: 'TODO', label: 'À faire' },
    { value: 'IN_PROGRESS', label: 'En cours' },
    { value: 'REVIEW', label: 'En revue' },
    { value: 'DONE', label: 'Terminée' },
  ];
  readonly priorities: { value: TaskPriority; label: string }[] = [
    { value: 'LOW', label: 'Basse' },
    { value: 'MEDIUM', label: 'Moyenne' },
    { value: 'HIGH', label: 'Haute' },
    { value: 'URGENT', label: 'Urgente' },
  ];

  readonly form = inject(FormBuilder).group({
    search: [''],
    projectId: [null as number | null],
    status: [null as TaskStatus | null],
    priority: [null as TaskPriority | null],
    assigneeId: [null as number | null],
    dueFrom: [null as Date | null],
    dueTo: [null as Date | null],
    overdue: [false],
  });

  constructor() {
    this.form.valueChanges
      .pipe(debounceTime(FILTER_DEBOUNCE_MS), takeUntilDestroyed())
      .subscribe(() => this.emit());
  }

  ngOnInit(): void {
    if (this.initialProjectId()) {
      this.form.controls.projectId.setValue(this.initialProjectId(), { emitEvent: false });
    }
    this.projectService.list().subscribe((projects) => this.projects.set(projects));
    this.userService.list().subscribe((users) => this.users.set(users));
  }

  reset(): void {
    this.form.reset({ search: '', overdue: false });
  }

  private emit(): void {
    const value = this.form.getRawValue();
    this.filterChange.emit({
      search: value.search,
      projectId: value.projectId,
      status: value.status,
      priority: value.priority,
      assigneeId: value.assigneeId,
      dueFrom: toIsoDate(value.dueFrom),
      dueTo: toIsoDate(value.dueTo),
      overdue: value.overdue,
    });
  }
}
