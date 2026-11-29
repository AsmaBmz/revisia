import { Component, computed, input } from '@angular/core';
import { MatIconModule } from '@angular/material/icon';
import { QuizStatus } from '../core/models';

const LABELS: Record<QuizStatus, { label: string; icon: string }> = {
  GENERATING: { label: 'Génération IA…', icon: 'autorenew' },
  DRAFT: { label: 'Brouillon à relire', icon: 'rate_review' },
  PUBLISHED: { label: 'Publié', icon: 'check_circle' },
  FAILED: { label: 'Échec', icon: 'error' },
};

/** Pastille colorée indiquant l'état d'un quiz. */
@Component({
  selector: 'app-status-chip',
  imports: [MatIconModule],
  template: `
    <span class="chip" [class]="'chip status-' + status()">
      <mat-icon [class.spin]="status() === 'GENERATING'">{{ info().icon }}</mat-icon>
      {{ info().label }}
    </span>
  `,
})
export class StatusChip {
  status = input.required<QuizStatus>();
  info = computed(() => LABELS[this.status()]);
}
