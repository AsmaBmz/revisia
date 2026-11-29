import { Component, computed, input } from '@angular/core';

export interface Bar {
  label: string;
  value: number;
  hint?: string;
}

/** Histogramme horizontal simple (HTML/CSS), utilisé par le tableau de bord. */
@Component({
  selector: 'app-bar-chart',
  template: `
    <div class="bars">
      @for (bar of data(); track bar.label) {
        <div class="bar-row" [title]="bar.hint ?? ''">
          <span class="bar-label">{{ bar.label }}</span>
          <div class="bar-track">
            <div class="bar-fill" [style.width.%]="(bar.value / max()) * 100" [style.background]="color()"></div>
          </div>
          <span class="bar-value">{{ bar.value }}{{ suffix() }}</span>
        </div>
      } @empty {
        <p class="muted small">Pas encore de données.</p>
      }
    </div>
  `,
  styles: `
    .bars { display: flex; flex-direction: column; gap: 10px; }
    .bar-row { display: grid; grid-template-columns: 110px 1fr 56px; align-items: center; gap: 10px; font-size: 13px; }
    .bar-label { color: var(--mat-sys-on-surface-variant); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
    .bar-track { height: 14px; border-radius: 7px; background: var(--mat-sys-surface-container-high); overflow: hidden; }
    .bar-fill { height: 100%; border-radius: 7px; transition: width .8s ease-out; min-width: 2px; }
    .bar-value { text-align: right; font-weight: 600; }
  `,
})
export class BarChart {
  data = input.required<Bar[]>();
  suffix = input('');
  color = input('var(--mat-sys-primary)');
  fixedMax = input<number | null>(null);
  max = computed(() => this.fixedMax() ?? Math.max(1, ...this.data().map((d) => d.value)));
}
