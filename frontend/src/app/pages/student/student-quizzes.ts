import { Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatButtonToggleModule } from '@angular/material/button-toggle';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { forkJoin } from 'rxjs';
import { ApiService } from '../../core/api.service';
import { AuthService } from '../../core/auth.service';
import { AttemptSummary, QuizSummary } from '../../core/models';
import { QuizCard } from '../../shared/quiz-card';

/** Scénario étudiant, étape 1 : choix d'un quiz parmi les quiz publiés. */
@Component({
  selector: 'app-student-quizzes',
  imports: [FormsModule, RouterLink, MatButtonModule, MatButtonToggleModule, MatIconModule, MatFormFieldModule, MatInputModule, MatProgressBarModule, QuizCard],
  template: `
    <div class="page-head">
      <div>
        <h1>Bonjour {{ auth.user()?.firstName }} 👋</h1>
        <p class="muted">Choisissez un quiz pour vous entraîner. Toutes les questions ont été validées par vos enseignants.</p>
      </div>
    </div>

    <div class="toolbar-row">
      <mat-form-field appearance="outline" class="search dense">
        <mat-icon matPrefix>search</mat-icon>
        <input matInput placeholder="Rechercher un quiz, un cours, un enseignant…" [ngModel]="search()" (ngModelChange)="search.set($event)" />
      </mat-form-field>
      <mat-button-toggle-group [value]="difficulty()" (change)="difficulty.set($event.value)">
        <mat-button-toggle value="">Tous</mat-button-toggle>
        <mat-button-toggle value="FACILE">Facile</mat-button-toggle>
        <mat-button-toggle value="MOYEN">Moyen</mat-button-toggle>
        <mat-button-toggle value="DIFFICILE">Difficile</mat-button-toggle>
      </mat-button-toggle-group>
    </div>

    @if (loading()) { <mat-progress-bar mode="indeterminate" /> }

    <div class="grid">
      @for (q of filtered(); track q.id) {
        <app-quiz-card [quiz]="q" [badge]="best(q.id)">
          <a mat-flat-button [routerLink]="['/etudiant/quiz', q.id]">
            <mat-icon>play_arrow</mat-icon> {{ best(q.id) ? 'Recommencer' : 'Commencer' }}
          </a>
        </app-quiz-card>
      } @empty {
        @if (!loading()) { <div class="empty"><img src="empty.svg" alt="" width="160" /><p>Aucun quiz ne correspond à votre recherche.</p></div> }
      }
    </div>
  `,
})
export class StudentQuizzes {
  auth = inject(AuthService);
  quizzes = signal<QuizSummary[]>([]);
  attempts = signal<AttemptSummary[]>([]);
  loading = signal(true);
  search = signal('');
  difficulty = signal('');

  filtered = computed(() => {
    const s = this.search().toLowerCase().trim();
    return this.quizzes().filter(
      (q) =>
        (!this.difficulty() || q.difficulty === this.difficulty()) &&
        (!s || [q.title, q.courseTitle, q.teacherName].some((v) => v.toLowerCase().includes(s)))
    );
  });

  constructor() {
    const api = inject(ApiService);
    forkJoin([api.publishedQuizzes(), api.myAttempts()]).subscribe({
      next: ([quizzes, attempts]) => {
        this.quizzes.set(quizzes);
        this.attempts.set(attempts);
        this.loading.set(false);
      },
      error: () => this.loading.set(false),
    });
  }

  /** Meilleure note de l'étudiant sur ce quiz (badge sur la carte). */
  best(quizId: number): string | null {
    const scores = this.attempts().filter((a) => a.quizId === quizId).map((a) => a.score);
    return scores.length ? `Meilleure note : ${Math.max(...scores)}/20` : null;
  }
}
