import { Component, computed, inject, input, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatSnackBar } from '@angular/material/snack-bar';
import { ApiService } from '../../core/api.service';
import { errorMessage } from '../../core/auth.interceptor';
import { DIFFICULTY_LABELS, Question, QuestionRequest, QuizDetail } from '../../core/models';
import { confirm } from '../../shared/confirm-dialog';
import { QuestionEditor } from '../../shared/question-editor';
import { StatusChip } from '../../shared/status-chip';

/** Scénario enseignant, étapes 3 et 4 : relecture des questions proposées par l'IA, puis publication. */
@Component({
  selector: 'app-review-quiz',
  imports: [FormsModule, RouterLink, MatButtonModule, MatIconModule, MatFormFieldModule, MatInputModule, MatProgressBarModule, QuestionEditor, StatusChip],
  template: `
    @if (detail(); as d) {
      <header class="review-head">
        <img class="review-cover" [src]="d.quiz.coverUrl" alt="Couverture du cours" />
        <div class="review-info">
          <a routerLink="/prof/quiz" class="back"><mat-icon inline>arrow_back</mat-icon> Mes quiz</a>
          @if (editingTitle()) {
            <div class="title-edit">
              <mat-form-field appearance="outline" class="full dense"><input matInput [(ngModel)]="title" /></mat-form-field>
              <button mat-icon-button (click)="saveTitle()"><mat-icon>check</mat-icon></button>
            </div>
          } @else {
            <h1>{{ d.quiz.title }}
              @if (!readonly()) { <button mat-icon-button (click)="title = d.quiz.title; editingTitle.set(true)"><mat-icon>edit</mat-icon></button> }
            </h1>
          }
          <p class="muted">{{ d.quiz.courseTitle }} · {{ labels[d.quiz.difficulty] }} · {{ d.questions.length }} questions</p>
          <div class="chips-row">
            <app-status-chip [status]="d.quiz.status" />
            @if (d.quiz.aiModel) { <span class="chip"><mat-icon>auto_awesome</mat-icon> {{ d.quiz.aiModel }}</span> }
            <span class="chip"><mat-icon>verified</mat-icon> {{ checkedCount() }}/{{ d.questions.length }} vérifiées</span>
          </div>
        </div>
        @if (!readonly()) {
          <div class="review-actions">
            <button mat-flat-button (click)="publish()" [disabled]="!d.questions.length || busy()">
              <mat-icon>publish</mat-icon> Publier le quiz
            </button>
          </div>
        }
      </header>

      @if (!readonly()) {
        <div class="info-banner">
          <mat-icon>info</mat-icon>
          <span>Ces questions ont été <strong>proposées par l'IA</strong>. Relisez-les, corrigez ou supprimez-les :
          les étudiants ne les verront qu'après votre publication.</span>
        </div>
      }
      @if (busy()) { <mat-progress-bar mode="indeterminate" /> }

      <div class="question-list">
        @for (q of d.questions; track q.id; let i = $index) {
          <app-question-editor [question]="q" [index]="i" [readonly]="readonly()"
                               (save)="update(q, $event)" (remove)="remove(q)" />
        }
        @if (adding()) {
          <app-question-editor [index]="d.questions.length" [startInEdit]="true"
                               (save)="add($event)" (cancelled)="adding.set(false)" />
        }
      </div>

      @if (!readonly() && !adding()) {
        <button mat-stroked-button class="add-question" (click)="adding.set(true)"><mat-icon>add</mat-icon> Ajouter une question</button>
      }
    } @else {
      <mat-progress-bar mode="indeterminate" />
    }
  `,
})
export class ReviewQuiz implements OnInit {
  private api = inject(ApiService);
  private dialog = inject(MatDialog);
  private snack = inject(MatSnackBar);
  private router = inject(Router);

  id = input.required<string>();
  detail = signal<QuizDetail | null>(null);
  busy = signal(false);
  adding = signal(false);
  editingTitle = signal(false);
  title = '';
  labels = DIFFICULTY_LABELS;

  readonly = computed(() => this.detail()?.quiz.status === 'PUBLISHED');
  checkedCount = computed(() => this.detail()?.questions.filter((q) => q.editedByTeacher).length ?? 0);

  ngOnInit() {
    this.api.quiz(+this.id()).subscribe({
      next: (d) => this.detail.set(d),
      error: (err) => {
        this.snack.open(errorMessage(err), 'OK');
        this.router.navigateByUrl('/prof/quiz');
      },
    });
  }

  private patchQuestions(fn: (qs: Question[]) => Question[]) {
    this.detail.update((d) => (d ? { ...d, questions: fn(d.questions) } : d));
  }

  update(q: Question, req: QuestionRequest) {
    this.api.updateQuestion(+this.id(), q.id, req).subscribe({
      next: (saved) => {
        this.patchQuestions((qs) => qs.map((x) => (x.id === q.id ? saved : x)));
        this.snack.open('Question enregistrée');
      },
      error: (err) => this.snack.open(errorMessage(err), 'OK'),
    });
  }

  add(req: QuestionRequest) {
    this.api.addQuestion(+this.id(), req).subscribe({
      next: (saved) => {
        this.patchQuestions((qs) => [...qs, saved]);
        this.adding.set(false);
        this.snack.open('Question ajoutée');
      },
      error: (err) => this.snack.open(errorMessage(err), 'OK'),
    });
  }

  remove(q: Question) {
    confirm(this.dialog, { title: 'Supprimer la question ?', message: q.text, confirm: 'Supprimer', danger: true }).subscribe((ok) => {
      if (!ok) return;
      this.api.deleteQuestion(+this.id(), q.id).subscribe({
        next: () => this.patchQuestions((qs) => qs.filter((x) => x.id !== q.id).map((x, i) => ({ ...x, position: i + 1 }))),
        error: (err) => this.snack.open(errorMessage(err), 'OK'),
      });
    });
  }

  saveTitle() {
    this.api.renameQuiz(+this.id(), this.title).subscribe({
      next: (quiz) => {
        this.detail.update((d) => (d ? { ...d, quiz } : d));
        this.editingTitle.set(false);
      },
      error: (err) => this.snack.open(errorMessage(err), 'OK'),
    });
  }

  publish() {
    const d = this.detail()!;
    const unchecked = d.questions.length - this.checkedCount();
    const message = unchecked
      ? `${unchecked} question(s) n'ont pas été modifiées. En publiant, vous confirmez les avoir relues. Le quiz deviendra visible pour tous les étudiants.`
      : 'Le quiz deviendra visible pour tous les étudiants et ne pourra plus être modifié.';
    confirm(this.dialog, { title: 'Publier le quiz ?', message, confirm: 'Publier' }).subscribe((ok) => {
      if (!ok) return;
      this.busy.set(true);
      this.api.publish(d.quiz.id).subscribe({
        next: () => {
          this.snack.open('🎉 Quiz publié : il est maintenant visible par les étudiants');
          this.router.navigateByUrl('/prof/quiz');
        },
        error: (err) => {
          this.busy.set(false);
          this.snack.open(errorMessage(err), 'OK');
        },
      });
    });
  }
}
