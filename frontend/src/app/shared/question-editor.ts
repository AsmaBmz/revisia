import { Component, effect, input, output, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatRadioModule } from '@angular/material/radio';
import { MatTooltipModule } from '@angular/material/tooltip';
import { Question, QuestionRequest } from '../core/models';

/**
 * Affiche une question proposée par l'IA et permet à l'enseignant de la corriger
 * (énoncé, propositions, bonne réponse, explication) ou de la supprimer.
 */
@Component({
  selector: 'app-question-editor',
  imports: [FormsModule, MatCardModule, MatButtonModule, MatIconModule, MatFormFieldModule, MatInputModule, MatRadioModule, MatTooltipModule],
  template: `
    <mat-card appearance="outlined" class="question-card" [class.editing]="editing()">
      <mat-card-content>
        <div class="q-head">
          <span class="q-number">{{ index() + 1 }}</span>
          @if (question()?.editedByTeacher) {
            <span class="tag tag-human" matTooltip="Modifiée par l'enseignant"><mat-icon inline>edit</mat-icon> Vérifiée</span>
          } @else if (question()) {
            <span class="tag tag-ai" matTooltip="Proposée par l'IA"><mat-icon inline>auto_awesome</mat-icon> IA</span>
          }
          <span class="spacer"></span>
          @if (!readonly() && !editing()) {
            <button mat-icon-button matTooltip="Modifier" (click)="startEdit()"><mat-icon>edit</mat-icon></button>
            <button mat-icon-button matTooltip="Supprimer" (click)="remove.emit()"><mat-icon>delete_outline</mat-icon></button>
          }
        </div>

        @if (!editing()) {
          <p class="q-text">{{ question()?.text }}</p>
          <ol class="options" type="A">
            @for (opt of question()?.options; track $index) {
              <li [class.correct]="$index === question()?.correctIndex">
                {{ opt }}
                @if ($index === question()?.correctIndex) { <mat-icon inline>check</mat-icon> }
              </li>
            }
          </ol>
          @if (question()?.explanation) {
            <p class="explanation"><mat-icon inline>lightbulb</mat-icon> {{ question()?.explanation }}</p>
          }
        } @else {
          <mat-form-field appearance="outline" class="full">
            <mat-label>Énoncé de la question</mat-label>
            <textarea matInput rows="2" [(ngModel)]="text" required></textarea>
          </mat-form-field>

          <p class="muted small">Propositions (cochez la bonne réponse)</p>
          <mat-radio-group [(ngModel)]="correctIndex" class="option-edit-list">
            @for (opt of options; track $index; let i = $index) {
              <div class="option-edit">
                <mat-radio-button [value]="i" [attr.aria-label]="'Bonne réponse : proposition ' + (i + 1)" />
                <mat-form-field appearance="outline" class="full dense">
                  <input matInput [(ngModel)]="options[i]" [placeholder]="'Proposition ' + (i + 1)" required />
                </mat-form-field>
                <button mat-icon-button (click)="removeOption(i)" [disabled]="options.length <= 2" matTooltip="Retirer">
                  <mat-icon>close</mat-icon>
                </button>
              </div>
            }
          </mat-radio-group>
          @if (options.length < 6) {
            <button mat-button (click)="options.push('')"><mat-icon>add</mat-icon> Ajouter une proposition</button>
          }

          <mat-form-field appearance="outline" class="full">
            <mat-label>Explication</mat-label>
            <textarea matInput rows="2" [(ngModel)]="explanation"></textarea>
          </mat-form-field>

          @if (formError()) { <p class="error small">{{ formError() }}</p> }
          <div class="actions-row">
            <button mat-button (click)="cancel()">Annuler</button>
            <button mat-flat-button (click)="submit()"><mat-icon>save</mat-icon> Enregistrer</button>
          </div>
        }
      </mat-card-content>
    </mat-card>
  `,
})
export class QuestionEditor {
  question = input<Question | null>(null);
  index = input(0);
  readonly = input(false);
  /** Ouvre directement le formulaire (création d'une nouvelle question). */
  startInEdit = input(false);

  save = output<QuestionRequest>();
  remove = output<void>();
  cancelled = output<void>();

  editing = signal(false);
  formError = signal<string | null>(null);

  text = '';
  options: string[] = [];
  correctIndex = 0;
  explanation = '';

  constructor() {
    effect(() => {
      if (this.startInEdit()) this.startEdit();
    });
  }

  startEdit() {
    const q = this.question();
    this.text = q?.text ?? '';
    this.options = q ? [...q.options] : ['', '', '', ''];
    this.correctIndex = q?.correctIndex ?? 0;
    this.explanation = q?.explanation ?? '';
    this.formError.set(null);
    this.editing.set(true);
  }

  removeOption(i: number) {
    this.options.splice(i, 1);
    if (this.correctIndex >= this.options.length) this.correctIndex = 0;
  }

  cancel() {
    this.editing.set(false);
    this.cancelled.emit();
  }

  submit() {
    if (!this.text.trim() || this.options.some((o) => !o.trim())) {
      this.formError.set("L'énoncé et toutes les propositions sont obligatoires.");
      return;
    }
    this.save.emit({
      text: this.text.trim(),
      options: this.options.map((o) => o.trim()),
      correctIndex: this.correctIndex,
      explanation: this.explanation.trim(),
    });
    this.editing.set(false);
  }
}
