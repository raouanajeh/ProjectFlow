import { ChangeDetectionStrategy, Component, input } from '@angular/core';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';

/** Indicateur de chargement centré. */
@Component({
  selector: 'app-loading-state',
  imports: [MatProgressSpinnerModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="loading" role="status" aria-live="polite">
      <mat-spinner diameter="36" />
      <span>{{ label() }}</span>
    </div>
  `,
  styles: `
    .loading {
      display: flex; flex-direction: column; align-items: center; gap: 12px;
      padding: 48px 0; color: var(--pf-text-muted);
    }
  `,
})
export class LoadingStateComponent {
  readonly label = input('Chargement…');
}
