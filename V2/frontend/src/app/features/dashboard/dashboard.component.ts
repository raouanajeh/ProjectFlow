import { DatePipe } from '@angular/common';
import {
  AfterViewInit, ChangeDetectionStrategy, Component, ElementRef, OnDestroy, OnInit, inject, signal, viewChild,
} from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { RouterLink } from '@angular/router';
import { ArcElement, BarController, BarElement, CategoryScale, Chart, DoughnutController, Legend, LinearScale, Tooltip } from 'chart.js';
import { Dashboard } from '../../core/models/dashboard.model';
import { priorityChartConfig, statusChartConfig } from './dashboard-charts';
import { AuthService } from '../../core/services/auth.service';
import { DashboardService } from '../../core/services/dashboard.service';
import { extractErrorMessage } from '../../core/services/notify.service';
import { EmptyStateComponent } from '../../shared/components/empty-state.component';
import { LoadingStateComponent } from '../../shared/components/loading-state.component';
import { PageHeaderComponent } from '../../shared/components/page-header.component';
import { TaskStatusLabelPipe } from '../../shared/pipes/label.pipes';

Chart.register(DoughnutController, ArcElement, BarController, BarElement, CategoryScale, LinearScale, Tooltip, Legend);

@Component({
  selector: 'app-dashboard',
  imports: [TaskStatusLabelPipe,DatePipe, RouterLink, MatIconModule, MatButtonModule, PageHeaderComponent, LoadingStateComponent, EmptyStateComponent],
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



  private renderCharts(): void {
    const data = this.dashboard();
    const statusCanvas = this.statusCanvas()?.nativeElement;
    const priorityCanvas = this.priorityCanvas()?.nativeElement;
    if (!data || !statusCanvas || !priorityCanvas) {
      return;
    }
    this.charts.forEach((chart) => chart.destroy());
    this.charts = [
      new Chart(statusCanvas, statusChartConfig(data.tasksByStatus)),
      new Chart(priorityCanvas, priorityChartConfig(data.tasksByPriority)),
    ];
  }
}
