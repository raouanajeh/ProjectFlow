import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';

const DEFAULT_AVATAR_SIZE_PX = 32;
const PALETTE = ['#6366f1', '#0ea5e9', '#14b8a6', '#f59e0b', '#ec4899', '#8b5cf6', '#22c55e'];

/** Avatar circulaire avec les initiales de l'utilisateur. */
@Component({
  selector: 'app-user-avatar',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `<span class="avatar" [style.background]="color()" [style.width.px]="size()"
    [style.height.px]="size()" [attr.title]="name()" [attr.aria-label]="name()">{{ initials() }}</span>`,
  styles: `
    .avatar {
      display: inline-flex; align-items: center; justify-content: center; border-radius: 50%;
      color: #fff; font-weight: 600; font-size: 0.75rem; flex-shrink: 0; letter-spacing: 0.02em;
    }
  `,
})
export class UserAvatarComponent {
  readonly name = input.required<string>();
  readonly size = input(DEFAULT_AVATAR_SIZE_PX);

  readonly initials = computed(() =>
    this.name()
      .split(' ')
      .filter((part) => part.length > 0)
      .slice(0, 2)
      .map((part) => part[0].toUpperCase())
      .join(''),
  );

  readonly color = computed(() => {
    const hash = [...this.name()].reduce((sum, char) => sum + char.charCodeAt(0), 0);
    return PALETTE[hash % PALETTE.length];
  });
}
