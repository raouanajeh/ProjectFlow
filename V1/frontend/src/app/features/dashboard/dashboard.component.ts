import { DatePipe } from '@angular/common';
import {
  AfterViewInit, ChangeDetectionStrategy, Component, ElementRef, OnDestroy, OnInit, inject, signal, viewChild,
} from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { RouterLink } from '@angular/router';
import { ArcElement, BarController, BarElement, CategoryScale, Chart, DoughnutController, Legend, LinearScale, Tooltip } from 'chart.js';
import { Dashboard } from '../../core/models/dashboard.model';
import { TaskPriority, TaskStatus } from '../../core/models/task.model';
import { AuthService } from '../../core/services/auth.service';
import { DashboardService } from '../../core/services/dashboard.service';
import { extractErrorMessage } from '../../core/services/notify.service';
import { EmptyStateComponent } from '../../shared/components/empty-state.component';
import { LoadingStateComponent } from '../../shared/components/loading-state.component';
import { PageHeaderComponent } from '../../shared/components/page-header.component';

Chart.register(DoughnutController, ArcElement, BarController, BarElement, CategoryScale, LinearScale, Tooltip, Legend);

@Component({
  selector: 'app-dashboard',
  imports: [DatePipe, RouterLink, MatIconModule, MatButtonModule, PageHeaderComponent, LoadingStateComponent, EmptyStateComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './dashboard.component.html',
  styleUrl: './dashboard.component.scss',
})
export class DashboardComponent implements OnInit, AfterViewInit, OnDestroy {
  private readonly dashboardService = inject(DashboardService);
  readonly auth = inject(AuthService);

  readonly dashboard = signal<Dashboard | null>(null);
  readonly loading = signal(true);
  readonly error = signal<string | null>(null);

  private readonly statusCanvas = viewChild<ElementRef<HTMLCanvasElement>>('statusChart');
  private readonly priorityCanvas = viewChild<ElementRef<HTMLCanvasElement>>('priorityChart');
  private charts: Chart[] = [];

  ngOnInit(): void {
    this.load();
  }

  ngAfterViewInit(): void {
    this.renderCharts();
  }

  ngOnDestroy(): void {
    this.charts.forEach((chart) => chart.destroy());
  }

  load(): void {
    this.loading.set(true);
    this.error.set(null);
    this.dashboardService.get().subscribe({
      next: (data) => {
        this.dashboard.set(data);
        this.loading.set(false);
        setTimeout(() => this.renderCharts());
      },
      error: (error) => {
        this.loading.set(false);
        this.error.set(extractErrorMessage(error, 'Impossible de charger le tableau de bord'));
      },
    });
  }

  statusLabel(status: TaskStatus): string {
    switch (status) {
      case 'TODO':
        return 'À faire';
      case 'IN_PROGRESS':
        return 'En cours';
      case 'REVIEW':
        return 'En revue';
      case 'DONE':
        return 'Terminée';
      default:
        return status;
    }
  }

  priorityLabel(priority: TaskPriority): string {
    switch (priority) {
      case 'LOW':
        return 'Basse';
      case 'MEDIUM':
        return 'Moyenne';
      case 'HIGH':
        return 'Haute';
      case 'URGENT':
        return 'Urgente';
      default:
        return priority;
    }
  }

  private renderCharts(): void {
    const data = this.dashboard();
    const statusCanvas = this.statusCanvas()?.nativeElement;
    const priorityCanvas = this.priorityCanvas()?.nativeElement;
    if (!data || !statusCanvas || !priorityCanvas) {
      return;
    }
    this.charts.forEach((chart) => chart.destroy());
    const statuses: TaskStatus[] = ['TODO', 'IN_PROGRESS', 'REVIEW', 'DONE'];
    const priorities: TaskPriority[] = ['LOW', 'MEDIUM', 'HIGH', 'URGENT'];
    this.charts = [
      new Chart(statusCanvas, {
        type: 'doughnut',
        data: {
          labels: statuses.map((status) => this.statusLabel(status)),
          datasets: [{
            data: statuses.map((status) => data.tasksByStatus[status] ?? 0),
            backgroundColor: ['#94a3b8', '#3b82f6', '#a855f7', '#22c55e'],
            borderWidth: 0,
          }],
        },
        options: { cutout: '68%', plugins: { legend: { position: 'bottom' } }, maintainAspectRatio: false },
      }),
      new Chart(priorityCanvas, {
        type: 'bar',
        data: {
          labels: priorities.map((priority) => this.priorityLabel(priority)),
          datasets: [{
            label: 'Tâches',
            data: priorities.map((priority) => data.tasksByPriority[priority] ?? 0),
            backgroundColor: ['#94a3b8', '#38bdf8', '#fb923c', '#ef4444'],
            borderRadius: 8,
          }],
        },
        options: {
          plugins: { legend: { display: false } },
          scales: { y: { beginAtZero: true, ticks: { precision: 0 } } },
          maintainAspectRatio: false,
        },
      }),
    ];
  }
}
