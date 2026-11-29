import { DatePipe } from '@angular/common';
import { Component, input } from '@angular/core';
import { MatCardModule } from '@angular/material/card';
import { MatIconModule } from '@angular/material/icon';
import { DIFFICULTY_LABELS, QuizSummary } from '../core/models';
import { StatusChip } from './status-chip';

/** Carte d'un quiz avec l'image de couverture du cours. Les boutons sont fournis par le parent (ng-content). */
@Component({
  selector: 'app-quiz-card',
  imports: [MatCardModule, MatIconModule, StatusChip, DatePipe],
  template: `
    <mat-card class="quiz-card" appearance="outlined">
      <div class="cover">
        <img [src]="quiz().coverUrl" [alt]="'Couverture du cours ' + quiz().courseTitle" loading="lazy" />
        @if (showStatus()) {
          <app-status-chip class="cover-chip" [status]="quiz().status" />
        }
        @if (badge()) {
          <span class="cover-badge">{{ badge() }}</span>
        }
      </div>
      <mat-card-content>
        <h3 class="quiz-title">{{ quiz().title }}</h3>
        <p class="muted small">{{ quiz().courseTitle }}</p>
        <div class="meta">
          <span><mat-icon inline>help_outline</mat-icon> {{ quiz().questionCount || quiz().requestedCount }} questions</span>
          <span class="diff diff-{{ quiz().difficulty }}">{{ labels[quiz().difficulty] }}</span>
        </div>
        <p class="muted small">
          <mat-icon inline>person</mat-icon> {{ quiz().teacherName }} ·
          {{ quiz().publishedAt ?? quiz().createdAt | date: 'd MMM yyyy' }}
        </p>
        @if (quiz().status === 'FAILED' && quiz().errorMessage) {
          <p class="error small">{{ quiz().errorMessage }}</p>
        }
      </mat-card-content>
      <mat-card-actions align="end">
        <ng-content />
      </mat-card-actions>
    </mat-card>
  `,
})
export class QuizCard {
  quiz = input.required<QuizSummary>();
  showStatus = input(false);
  badge = input<string | null>(null);
  labels = DIFFICULTY_LABELS;
}
