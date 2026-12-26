import { ChartConfiguration } from 'chart.js';
import { TASK_PRIORITIES, TASK_STATUSES, TaskPriority, TaskStatus } from '../../core/models/task.model';
import { TASK_PRIORITY_LABELS, TASK_STATUS_LABELS } from '../../shared/utils/labels';

const STATUS_COLORS: Record<TaskStatus, string> = {
  TODO: '#94a3b8',
  IN_PROGRESS: '#3b82f6',
  REVIEW: '#a855f7',
  DONE: '#22c55e',
};

const PRIORITY_COLORS: Record<TaskPriority, string> = {
  LOW: '#94a3b8',
  MEDIUM: '#38bdf8',
  HIGH: '#fb923c',
  URGENT: '#ef4444',
};

const DOUGHNUT_CUTOUT = '68%';
const BAR_RADIUS = 8;

/** Configuration du graphique en anneau : répartition des tâches par statut. */
export function statusChartConfig(counts: Record<TaskStatus, number>): ChartConfiguration<'doughnut'> {
  return {
    type: 'doughnut',
    data: {
      labels: TASK_STATUSES.map((status) => TASK_STATUS_LABELS[status]),
      datasets: [{
        data: TASK_STATUSES.map((status) => counts[status] ?? 0),
        backgroundColor: TASK_STATUSES.map((status) => STATUS_COLORS[status]),
        borderWidth: 0,
      }],
    },
    options: { cutout: DOUGHNUT_CUTOUT, plugins: { legend: { position: 'bottom' } }, maintainAspectRatio: false },
  };
}

/** Configuration du graphique en barres : répartition des tâches par priorité. */
export function priorityChartConfig(counts: Record<TaskPriority, number>): ChartConfiguration<'bar'> {
  return {
    type: 'bar',
    data: {
      labels: TASK_PRIORITIES.map((priority) => TASK_PRIORITY_LABELS[priority]),
      datasets: [{
        label: 'Tâches',
        data: TASK_PRIORITIES.map((priority) => counts[priority] ?? 0),
        backgroundColor: TASK_PRIORITIES.map((priority) => PRIORITY_COLORS[priority]),
        borderRadius: BAR_RADIUS,
      }],
    },
    options: {
      plugins: { legend: { display: false } },
      scales: { y: { beginAtZero: true, ticks: { precision: 0 } } },
      maintainAspectRatio: false,
    },
  };
}
