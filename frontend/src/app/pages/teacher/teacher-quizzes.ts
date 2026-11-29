import { Component, OnDestroy, computed, effect, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatButtonToggleModule } from '@angular/material/button-toggle';
import { MatDialog } from '@angular/material/dialog';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatSnackBar } from '@angular/material/snack-bar';
import { ApiService } from '../../core/api.service';
import { errorMessage } from '../../core/auth.interceptor';
import { QuizStatus, QuizSummary } from '../../core/models';
import { NotificationService } from '../../core/notification.service';
import { confirm } from '../../shared/confirm-dialog';
import { QuizCard } from '../../shared/quiz-card';

@Component({
  selector: 'app-teacher-quizzes',
  imports: [RouterLink, MatButtonModule, MatButtonToggleModule, MatIconModule, MatProgressBarModule, QuizCard],
  template: `
    <div class="page-head">
      <div>
        <h1>Mes quiz</h1>
        <p class="muted">L'IA propose des brouillons, vous les relisez puis vous les publiez.</p>
      </div>
      <a mat-flat-button routerLink="/prof/quiz/nouveau"><mat-icon>add</mat-icon> Nouveau quiz</a>
    </div>

    <mat-button-toggle-group [value]="filter()" (change)="filter.set($event.value)" class="filters">
      <mat-button-toggle value="ALL">Tous ({{ quizzes().length }})</mat-button-toggle>
      <mat-button-toggle value="DRAFT">À relire ({{ count('DRAFT') }})</mat-button-toggle>
      <mat-button-toggle value="GENERATING">En génération ({{ count('GENERATING') }})</mat-button-toggle>
      <mat-button-toggle value="PUBLISHED">Publiés ({{ count('PUBLISHED') }})</mat-button-toggle>
    </mat-button-toggle-group>

    @if (loading()) { <mat-progress-bar mode="indeterminate" /> }

    <div class="grid">
      @for (q of filtered(); track q.id) {
        <app-quiz-card [quiz]="q" [showStatus]="true">
          @switch (q.status) {
            @case ('GENERATING') {
              <span class="muted small generating"><mat-icon class="spin" inline>autorenew</mat-icon> L'IA rédige les questions…</span>
            }
            @case ('DRAFT') {
              <button mat-button (click)="remove(q)"><mat-icon>delete_outline</mat-icon></button>
              <a mat-flat-button [routerLink]="['/prof/quiz', q.id, 'relecture']"><mat-icon>rate_review</mat-icon> Relire</a>
            }
            @case ('PUBLISHED') {
              <a mat-button [routerLink]="['/prof/quiz', q.id, 'relecture']">Voir</a>
              <a mat-flat-button routerLink="/prof/tableau-de-bord" [queryParams]="{ quiz: q.id }"><mat-icon>insights</mat-icon> Résultats</a>
            }
            @case ('FAILED') {
              <button mat-button (click)="remove(q)"><mat-icon>delete_outline</mat-icon> Supprimer</button>
              <a mat-stroked-button [routerLink]="['/prof/quiz', q.id, 'relecture']">Compléter à la main</a>
            }
          }
        </app-quiz-card>
      } @empty {
        @if (!loading()) {
          <div class="empty">
            <img src="empty.svg" alt="" width="160" />
            <p>Aucun quiz ici pour le moment.</p>
            <a mat-flat-button routerLink="/prof/quiz/nouveau">Créer un quiz à partir d'un cours</a>
          </div>
        }
      }
    </div>
  `,
})
export class TeacherQuizzes implements OnDestroy {
  private api = inject(ApiService);
  private dialog = inject(MatDialog);
  private snack = inject(MatSnackBar);
  private notifications = inject(NotificationService);

  quizzes = signal<QuizSummary[]>([]);
  loading = signal(true);
  filter = signal<'ALL' | QuizStatus>('ALL');
  filtered = computed(() => this.quizzes().filter((q) => this.filter() === 'ALL' || q.status === this.filter()));
  private timer?: ReturnType<typeof setInterval>;

  constructor() {
    this.load();
    // Rafraîchit la liste quand une notification "brouillon prêt" arrive
    effect(() => {
      if (this.notifications.tick() > 0) this.load();
    });
    // Tant qu'un quiz est en génération, on rafraîchit régulièrement
    this.timer = setInterval(() => {
      if (this.quizzes().some((q) => q.status === 'GENERATING')) this.load();
    }, 4000);
  }

  ngOnDestroy() {
    clearInterval(this.timer);
  }

  count(status: QuizStatus) {
    return this.quizzes().filter((q) => q.status === status).length;
  }

  load() {
    this.api.myQuizzes().subscribe({
      next: (list) => {
        this.quizzes.set(list);
        this.loading.set(false);
      },
      error: (err) => {
        this.snack.open(errorMessage(err), 'OK');
        this.loading.set(false);
      },
    });
  }

  remove(q: QuizSummary) {
    confirm(this.dialog, { title: 'Supprimer le quiz ?', message: `« ${q.title} » sera définitivement supprimé.`, confirm: 'Supprimer', danger: true })
      .subscribe((ok) => {
        if (!ok) return;
        this.api.deleteQuiz(q.id).subscribe({
          next: () => {
            this.quizzes.update((l) => l.filter((x) => x.id !== q.id));
            this.snack.open('Quiz supprimé');
          },
          error: (err) => this.snack.open(errorMessage(err), 'OK'),
        });
      });
  }
}
