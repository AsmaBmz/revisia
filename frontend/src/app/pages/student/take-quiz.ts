import { Component, computed, inject, input, OnInit, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatSnackBar } from '@angular/material/snack-bar';
import { ApiService } from '../../core/api.service';
import { errorMessage } from '../../core/auth.interceptor';
import { QuizDetail } from '../../core/models';
import { confirm } from '../../shared/confirm-dialog';

/** Scénario étudiant, étape 2 : répondre aux questions puis valider la tentative. */
@Component({
  selector: 'app-take-quiz',
  imports: [RouterLink, MatButtonModule, MatIconModule, MatProgressBarModule],
  template: `
    @if (detail(); as d) {
      <div class="take-head" [style.backgroundImage]="'url(' + d.quiz.coverUrl + ')'">
        <div class="take-head-inner">
          <a routerLink="/etudiant/quiz" class="back light"><mat-icon inline>arrow_back</mat-icon> Quitter</a>
          <h1>{{ d.quiz.title }}</h1>
          <p>{{ d.quiz.courseTitle }} · {{ d.quiz.teacherName }}</p>
        </div>
      </div>

      <div class="take-body">
        <div class="progress-info">
          <span>Question {{ current() + 1 }} / {{ d.questions.length }}</span>
          <span class="muted">{{ answeredCount() }} répondue(s)</span>
        </div>
        <mat-progress-bar mode="determinate" [value]="((current() + 1) / d.questions.length) * 100" />

        @if (question(); as q) {
          <h2 class="question-text">{{ q.text }}</h2>
          <div class="answer-list" role="radiogroup" [attr.aria-label]="q.text">
            @for (opt of q.options; track $index) {
              <button class="answer" role="radio" [attr.aria-checked]="answers()[q.id] === $index"
                      [class.selected]="answers()[q.id] === $index" (click)="choose(q.id, $index)">
                <span class="letter">{{ letters[$index] }}</span>
                <span>{{ opt }}</span>
              </button>
            }
          </div>
        }

        <div class="dots">
          @for (q of d.questions; track q.id; let i = $index) {
            <button class="dot" [class.done]="answers()[q.id] !== undefined" [class.current]="i === current()"
                    (click)="current.set(i)" [attr.aria-label]="'Aller à la question ' + (i + 1)">{{ i + 1 }}</button>
          }
        </div>

        <div class="actions-row spread">
          <button mat-stroked-button (click)="current.set(current() - 1)" [disabled]="current() === 0">
            <mat-icon>chevron_left</mat-icon> Précédente
          </button>
          @if (current() < d.questions.length - 1) {
            <button mat-flat-button (click)="current.set(current() + 1)">Suivante <mat-icon iconPositionEnd>chevron_right</mat-icon></button>
          } @else {
            <button mat-flat-button (click)="submit()" [disabled]="submitting()">
              <mat-icon>task_alt</mat-icon> Valider ma tentative
            </button>
          }
        </div>
      </div>
    } @else {
      <mat-progress-bar mode="indeterminate" />
    }
  `,
})
export class TakeQuiz implements OnInit {
  private api = inject(ApiService);
  private router = inject(Router);
  private dialog = inject(MatDialog);
  private snack = inject(MatSnackBar);

  id = input.required<string>();
  detail = signal<QuizDetail | null>(null);
  current = signal(0);
  answers = signal<Record<number, number>>({});
  submitting = signal(false);
  letters = ['A', 'B', 'C', 'D', 'E', 'F'];

  question = computed(() => this.detail()?.questions[this.current()]);
  answeredCount = computed(() => Object.keys(this.answers()).length);

  ngOnInit() {
    this.api.quiz(+this.id()).subscribe({
      next: (d) => this.detail.set(d),
      error: (err) => {
        this.snack.open(errorMessage(err), 'OK');
        this.router.navigateByUrl('/etudiant/quiz');
      },
    });
  }

  choose(questionId: number, index: number) {
    this.answers.update((a) => ({ ...a, [questionId]: index }));
  }

  submit() {
    const d = this.detail()!;
    const missing = d.questions.length - this.answeredCount();
    if (missing > 0) {
      confirm(this.dialog, {
        title: 'Valider quand même ?',
        message: `Vous n'avez pas répondu à ${missing} question(s). Elles seront comptées comme fausses.`,
        confirm: 'Valider',
      }).subscribe((ok) => ok && this.send());
    } else {
      this.send();
    }
  }

  private send() {
    const d = this.detail()!;
    this.submitting.set(true);
    const answers = d.questions.map((q) => ({ questionId: q.id, chosenIndex: this.answers()[q.id] ?? null }));
    this.api.submitAttempt(d.quiz.id, answers).subscribe({
      next: (result) => this.router.navigate(['/etudiant/resultat', result.attempt.id]),
      error: (err) => {
        this.submitting.set(false);
        this.snack.open(errorMessage(err), 'OK');
      },
    });
  }
}
