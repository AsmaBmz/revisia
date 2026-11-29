import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, computed, inject, input, OnInit, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatTableModule } from '@angular/material/table';
import { switchMap, of } from 'rxjs';
import { ApiService } from '../../core/api.service';
import { QuizStats, QuizSummary } from '../../core/models';
import { BarChart } from '../../shared/bar-chart';

/** Scénario enseignant, étape 5 : suivi des résultats (données obtenues en GraphQL). */
@Component({
  selector: 'app-dashboard',
  imports: [RouterLink, DatePipe, DecimalPipe, MatCardModule, MatIconModule, MatButtonModule, MatTableModule, MatProgressBarModule, BarChart],
  template: `
    <div class="page-head">
      <div>
        <h1>Tableau de bord</h1>
        <p class="muted">Résultats de vos quiz publiés : tentatives, moyennes et questions les plus ratées.</p>
      </div>
    </div>

    @if (loading()) { <mat-progress-bar mode="indeterminate" /> }

    @if (!loading() && !quizzes().length) {
      <div class="empty"><img src="empty.svg" alt="" width="160" /><p>Publiez un quiz pour voir ses statistiques.</p>
        <a mat-flat-button routerLink="/prof/quiz">Mes quiz</a></div>
    }

    <div class="dash-layout">
      <aside class="quiz-tabs">
        @for (q of quizzes(); track q.id) {
          <button class="quiz-tab" [class.selected]="selectedId() === q.id" (click)="selectedId.set(q.id)">
            <img [src]="q.coverUrl" alt="" />
            <span>
              <strong>{{ q.title }}</strong><br />
              <span class="muted small">{{ statsFor(q.id)?.attemptsCount ?? 0 }} tentatives · moy. {{ statsFor(q.id)?.averageScore ?? 0 | number: '1.1-1' }}/20</span>
            </span>
          </button>
        }
      </aside>

      @if (selected(); as s) {
        <section class="dash-main">
          <div class="kpis">
            <div class="kpi"><mat-icon>groups</mat-icon><span class="kpi-value">{{ s.attemptsCount }}</span><span class="kpi-label">tentatives</span></div>
            <div class="kpi"><mat-icon>grade</mat-icon><span class="kpi-value">{{ s.averageScore | number: '1.1-2' }}<small>/20</small></span><span class="kpi-label">moyenne</span></div>
            <div class="kpi"><mat-icon>trending_up</mat-icon><span class="kpi-value">{{ s.successRate | number: '1.0-0' }}<small>%</small></span><span class="kpi-label">notes ≥ 10</span></div>
            <div class="kpi"><mat-icon>emoji_events</mat-icon><span class="kpi-value">{{ s.bestScore | number: '1.0-1' }} / {{ s.worstScore | number: '1.0-1' }}</span><span class="kpi-label">meilleure / pire note</span></div>
          </div>

          <div class="dash-grid">
            <mat-card appearance="outlined">
              <mat-card-content>
                <h3><mat-icon inline>bar_chart</mat-icon> Répartition des notes</h3>
                <app-bar-chart [data]="distribution()" suffix="" />
              </mat-card-content>
            </mat-card>
            <mat-card appearance="outlined">
              <mat-card-content>
                <h3><mat-icon inline>report</mat-icon> Questions les plus ratées</h3>
                <app-bar-chart [data]="missed()" suffix="%" [fixedMax]="100" color="var(--mat-sys-error)" />
              </mat-card-content>
            </mat-card>
          </div>

          <mat-card appearance="outlined">
            <mat-card-content>
              <h3><mat-icon inline>schedule</mat-icon> Dernières tentatives</h3>
              <table mat-table [dataSource]="s.recentAttempts" class="full">
                <ng-container matColumnDef="student">
                  <th mat-header-cell *matHeaderCellDef>Étudiant</th>
                  <td mat-cell *matCellDef="let a">{{ a.studentName }}</td>
                </ng-container>
                <ng-container matColumnDef="score">
                  <th mat-header-cell *matHeaderCellDef>Note</th>
                  <td mat-cell *matCellDef="let a"><span class="score-pill" [class.low]="a.score < 10">{{ a.score | number: '1.0-2' }}/20</span></td>
                </ng-container>
                <ng-container matColumnDef="answers">
                  <th mat-header-cell *matHeaderCellDef>Bonnes réponses</th>
                  <td mat-cell *matCellDef="let a">{{ a.correctCount }}/{{ a.total }}</td>
                </ng-container>
                <ng-container matColumnDef="date">
                  <th mat-header-cell *matHeaderCellDef>Date</th>
                  <td mat-cell *matCellDef="let a">{{ a.submittedAt | date: 'd MMM, HH:mm' }}</td>
                </ng-container>
                <tr mat-header-row *matHeaderRowDef="columns"></tr>
                <tr mat-row *matRowDef="let row; columns: columns"></tr>
              </table>
              @if (!s.recentAttempts.length) { <p class="muted small">Aucune tentative pour l'instant.</p> }
            </mat-card-content>
          </mat-card>
        </section>
      }
    </div>
  `,
})
export class Dashboard implements OnInit {
  private api = inject(ApiService);

  /** ?quiz=ID : quiz sélectionné à l'ouverture. */
  quiz = input<string>();

  quizzes = signal<QuizSummary[]>([]);
  stats = signal<QuizStats[]>([]);
  selectedId = signal<number | null>(null);
  loading = signal(true);
  columns = ['student', 'score', 'answers', 'date'];

  selected = computed(() => this.statsFor(this.selectedId()));
  distribution = computed(() => (this.selected()?.distribution ?? []).map((b) => ({ label: b.label + ' /20', value: b.count })));
  missed = computed(() =>
    (this.selected()?.mostMissed ?? []).map((m) => ({ label: 'Question ' + m.position, value: m.missRate, hint: m.questionText }))
  );

  ngOnInit() {
    this.api
      .myQuizzes()
      .pipe(
        switchMap((list) => {
          const published = list.filter((q) => q.status === 'PUBLISHED');
          this.quizzes.set(published);
          // Une seule requête GraphQL pour les statistiques de tous les quiz
          return published.length ? this.api.quizzesStats(published.map((q) => q.id)) : of([]);
        })
      )
      .subscribe({
        next: (stats) => {
          this.stats.set(stats);
          const preset = this.quizzes().find((q) => String(q.id) === this.quiz());
          this.selectedId.set(preset?.id ?? this.quizzes()[0]?.id ?? null);
          this.loading.set(false);
        },
        error: () => this.loading.set(false),
      });
  }

  statsFor(id: number | null) {
    return this.stats().find((s) => String(s.quizId) === String(id));
  }
}
