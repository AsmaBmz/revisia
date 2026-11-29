import { Component, computed, input } from '@angular/core';

/** Jauge circulaire (SVG) affichant une note sur 20. */
@Component({
  selector: 'app-score-ring',
  template: `
    <svg [attr.width]="size()" [attr.height]="size()" viewBox="0 0 120 120" role="img"
         [attr.aria-label]="'Note : ' + score() + ' sur 20'">
      <circle cx="60" cy="60" r="52" class="ring-bg" />
      <circle cx="60" cy="60" r="52" class="ring-value" [attr.stroke]="color()"
              [attr.stroke-dasharray]="circumference" [attr.stroke-dashoffset]="offset()"
              transform="rotate(-90 60 60)" />
      <text x="60" y="58" text-anchor="middle" class="ring-score">{{ score() }}</text>
      <text x="60" y="80" text-anchor="middle" class="ring-max">/ 20</text>
    </svg>
  `,
  styles: `
    .ring-bg { fill: none; stroke: var(--mat-sys-surface-container-high); stroke-width: 10; }
    .ring-value { fill: none; stroke-width: 10; stroke-linecap: round; transition: stroke-dashoffset 1s ease-out; }
    .ring-score { font-size: 30px; font-weight: 700; fill: var(--mat-sys-on-surface); }
    .ring-max { font-size: 13px; fill: var(--mat-sys-on-surface-variant); }
  `,
})
export class ScoreRing {
  score = input.required<number>();
  size = input(140);
  circumference = 2 * Math.PI * 52;
  offset = computed(() => this.circumference * (1 - Math.max(0, Math.min(20, this.score())) / 20));
  color = computed(() => (this.score() >= 14 ? '#16a34a' : this.score() >= 10 ? '#d97706' : '#dc2626'));
}
