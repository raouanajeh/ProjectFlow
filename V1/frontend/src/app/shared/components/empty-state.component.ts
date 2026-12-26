import { ChangeDetectionStrategy, Component, input } from '@angular/core';
import { MatIconModule } from '@angular/material/icon';

/** État vide : illustration, message et action optionnelle. */
@Component({
  selector: 'app-empty-state',
  imports: [MatIconModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="empty">
      <mat-icon>{{ icon() }}</mat-icon>
      <h3>{{ title() }}</h3>
      @if (message()) {
        <p>{{ message() }}</p>
      }
      <ng-content />
    </div>
  `,
  styles: `
    .empty {
      display: flex; flex-direction: column; align-items: center; text-align: center;
      padding: 48px 16px; color: var(--pf-text-muted);
      border: 1px dashed var(--pf-border); border-radius: 16px; background: var(--pf-surface);
    }
    mat-icon { font-size: 44px; width: 44px; height: 44px; color: var(--pf-primary-soft-text); }
    h3 { margin: 12px 0 4px; color: var(--pf-text); font-weight: 600; }
    p { margin: 0 0 16px; max-width: 420px; }
  `,
})
export class EmptyStateComponent {
  readonly icon = input('inbox');
  readonly title = input.required<string>();
  readonly message = input<string>();
}
