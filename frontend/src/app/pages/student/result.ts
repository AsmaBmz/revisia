import { Component, computed, inject, input, OnDestroy, OnInit, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { Subscription } from 'rxjs';
import { AiService } from '../../core/ai.service';
import { ApiService } from '../../core/api.service';
import { AnswerResult, AttemptResult } from '../../core/models';
import { ScoreRing } from '../../shared/score-ring';
import { StreamingText } from '../../shared/streaming-text';

interface Explanation {
  text: string;
  streaming: boolean;
}

/**
 * Scénario étudiant, étapes 3 et 4 : note immédiate + détail des réponses,
 * et explication de l'IA affichée mot après mot sur une question ratée.
 */
@Component({
  selector: 'app-result',
  imports: [RouterLink, MatButtonModule, MatIconModule, MatProgressBarModule, ScoreRing, StreamingText],
  template: `
    @if (result(); as r) {
      <section class="result-hero">
        <app-score-ring [score]="r.attempt.score" />
        <div>
          <p class="muted">{{ r.attempt.quizTitle }}</p>
          <h1>{{ message() }}</h1>
          <p>{{ r.attempt.correctCount }} bonne(s) réponse(s) sur {{ r.attempt.total }}</p>
          <div class="actions-row left">
            <a mat-flat-button [routerLink]="['/etudiant/quiz', r.attempt.quizId]"><mat-icon>replay</mat-icon> Recommencer</a>
            <a mat-stroked-button routerLink="/etudiant/quiz">Autres quiz</a>
          </div>
        </div>
      </section>

      <h2>Détail de vos réponses</h2>
      <div class="question-list">
        @for (a of r.answers; track a.questionId; let i = $index) {
          <div class="answer-review" [class.ok]="a.correct" [class.ko]="!a.correct">
            <div class="q-head">
              <span class="q-number">{{ i + 1 }}</span>
              <mat-icon class="verdict">{{ a.correct ? 'check_circle' : 'cancel' }}</mat-icon>
              <strong>{{ a.correct ? 'Bonne réponse' : 'Réponse incorrecte' }}</strong>
            </div>
            <p class="q-text">{{ a.questionText }}</p>
            <ul class="options review">
              @for (opt of a.options; track $index) {
                <li [class.correct]="$index === a.correctIndex" [class.wrong]="$index === a.chosenIndex && !a.correct">
                  {{ opt }}
                  @if ($index === a.chosenIndex) { <span class="your">votre réponse</span> }
                </li>
              }
            </ul>
            @if (a.chosenIndex < 0) { <p class="muted small">Pas de réponse.</p> }

            @if (!a.correct) {
              @if (explanations()[a.questionId]; as e) {
                <app-streaming-text [text]="e.text" [streaming]="e.streaming" />
              } @else {
                <button mat-stroked-button class="explain-btn" (click)="explain(a)">
                  <mat-icon>auto_awesome</mat-icon> Demander une explication à l'IA
                </button>
              }
            } @else if (a.explanation) {
              <p class="explanation"><mat-icon inline>lightbulb</mat-icon> {{ a.explanation }}</p>
            }
          </div>
        }
      </div>
    } @else {
      <mat-progress-bar mode="indeterminate" />
    }
  `,
})
export class Result implements OnInit, OnDestroy {
  private api = inject(ApiService);
  private ai = inject(AiService);
  private subs: Subscription[] = [];

  id = input.required<string>();
  result = signal<AttemptResult | null>(null);
  explanations = signal<Record<number, Explanation>>({});

  message = computed(() => {
    const s = this.result()?.attempt.score ?? 0;
    if (s >= 16) return 'Excellent travail ! 🎉';
    if (s >= 12) return 'Bien joué ! 👏';
    if (s >= 10) return 'Validé, continuez ! 💪';
    return 'Encore un effort 📚';
  });

  ngOnInit() {
    this.api.attempt(+this.id()).subscribe((r) => this.result.set(r));
  }

  explain(a: AnswerResult) {
    const set = (patch: Partial<Explanation>) =>
      this.explanations.update((all) => ({ ...all, [a.questionId]: { ...(all[a.questionId] ?? { text: '', streaming: true }), ...patch } }));
    set({ text: '', streaming: true });
    this.subs.push(
      this.ai.explain(this.result()!.attempt.id, a.questionId).subscribe({
        next: (word) => set({ text: (this.explanations()[a.questionId]?.text ?? '') + word }),
        complete: () => set({ streaming: false }),
        error: () => set({ text: "Désolé, l'explication n'a pas pu être générée. Réessayez plus tard.", streaming: false }),
      })
    );
  }

  ngOnDestroy() {
    this.subs.forEach((s) => s.unsubscribe());
  }
}
