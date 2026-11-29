import { Component, inject, input, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatButtonToggleModule } from '@angular/material/button-toggle';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatSliderModule } from '@angular/material/slider';
import { MatSnackBar } from '@angular/material/snack-bar';
import { MatStepperModule } from '@angular/material/stepper';
import { ApiService } from '../../core/api.service';
import { errorMessage } from '../../core/auth.interceptor';
import { Course, Difficulty } from '../../core/models';
import { FileDrop } from '../../shared/file-drop';

/**
 * Scénario enseignant, étapes 1 et 2 :
 * dépôt du cours (PDF + couverture), choix de la difficulté et du nombre de questions,
 * puis lancement de la génération en arrière-plan (réponse immédiate du serveur).
 */
@Component({
  selector: 'app-new-quiz',
  imports: [FormsModule, MatStepperModule, MatCardModule, MatButtonModule, MatButtonToggleModule, MatFormFieldModule, MatInputModule, MatIconModule, MatSliderModule, MatProgressBarModule, FileDrop],
  template: `
    <div class="page-head">
      <div>
        <h1>Nouveau quiz</h1>
        <p class="muted">Déposez votre cours : l'IA prépare un brouillon que vous validerez avant publication.</p>
      </div>
    </div>

    <mat-card appearance="outlined" class="narrow">
      @if (busy()) { <mat-progress-bar mode="indeterminate" /> }
      <mat-stepper linear #stepper>
        <!-- Étape 1 : le cours -->
        <mat-step [completed]="!!selectedCourse()" label="Le cours">
          <mat-button-toggle-group [(ngModel)]="mode" class="full mode-toggle">
            <mat-button-toggle value="upload"><mat-icon>upload_file</mat-icon> Déposer un PDF</mat-button-toggle>
            <mat-button-toggle value="existing" [disabled]="!courses().length"><mat-icon>menu_book</mat-icon> Cours déjà déposé</mat-button-toggle>
          </mat-button-toggle-group>

          @if (mode === 'upload') {
            <mat-form-field appearance="outline" class="full">
              <mat-label>Titre du cours</mat-label>
              <input matInput [(ngModel)]="title" required placeholder="Ex : Introduction aux réseaux" />
            </mat-form-field>
            <mat-form-field appearance="outline" class="full">
              <mat-label>Description (facultatif)</mat-label>
              <input matInput [(ngModel)]="description" />
            </mat-form-field>
            <div class="row2">
              <app-file-drop label="Cours au format PDF" hint="Glissez-déposez ou cliquez (20 Mo max)" accept="application/pdf"
                             icon="picture_as_pdf" (fileChange)="pdf = $event" />
              <app-file-drop label="Image de couverture" hint="Facultatif : sinon elle est générée" accept="image/*"
                             icon="image" [maxMb]="5" (fileChange)="cover = $event" />
            </div>
            <div class="actions-row">
              <button mat-flat-button (click)="upload(stepper)" [disabled]="!title.trim() || !pdf || busy()">
                <mat-icon>cloud_upload</mat-icon> Envoyer le cours
              </button>
            </div>
          } @else {
            <div class="course-pick">
              @for (c of courses(); track c.id) {
                <button class="course-option" [class.selected]="selectedCourse()?.id === c.id" (click)="selectedCourse.set(c)">
                  <img [src]="c.coverUrl" alt="" />
                  <span><strong>{{ c.title }}</strong><br /><span class="muted small">{{ c.pageCount }} page(s) · {{ c.textLength }} caractères</span></span>
                </button>
              }
            </div>
            <div class="actions-row">
              <button mat-flat-button matStepperNext [disabled]="!selectedCourse()">Continuer</button>
            </div>
          }
        </mat-step>

        <!-- Étape 2 : paramètres -->
        <mat-step label="Paramètres du quiz">
          @if (selectedCourse(); as c) {
            <div class="selected-course">
              <img [src]="c.coverUrl" alt="" />
              <div><strong>{{ c.title }}</strong><br /><span class="muted small">{{ c.pageCount }} page(s) lues par l'IA</span></div>
            </div>
          }
          <mat-form-field appearance="outline" class="full">
            <mat-label>Titre du quiz (facultatif)</mat-label>
            <input matInput [(ngModel)]="quizTitle" [placeholder]="'Quiz - ' + (selectedCourse()?.title ?? '')" />
          </mat-form-field>

          <p class="field-label">Niveau de difficulté</p>
          <mat-button-toggle-group [(ngModel)]="difficulty" class="full">
            <mat-button-toggle value="FACILE">🌱 Facile</mat-button-toggle>
            <mat-button-toggle value="MOYEN">📘 Moyen</mat-button-toggle>
            <mat-button-toggle value="DIFFICILE">🔥 Difficile</mat-button-toggle>
          </mat-button-toggle-group>

          <p class="field-label">Nombre de questions : <strong>{{ count }}</strong></p>
          <mat-slider min="5" max="20" step="1" discrete showTickMarks class="full">
            <input matSliderThumb [(ngModel)]="count" />
          </mat-slider>

          <div class="actions-row">
            <button mat-button matStepperPrevious>Retour</button>
            <button mat-flat-button (click)="generate()" [disabled]="busy()">
              <mat-icon>auto_awesome</mat-icon> Générer le brouillon avec l'IA
            </button>
          </div>
        </mat-step>
      </mat-stepper>
    </mat-card>
  `,
})
export class NewQuiz implements OnInit {
  private api = inject(ApiService);
  private router = inject(Router);
  private snack = inject(MatSnackBar);

  /** ?course=ID : pré-sélectionne un cours (lien depuis la page "Mes cours"). */
  course = input<string>();

  courses = signal<Course[]>([]);
  selectedCourse = signal<Course | null>(null);
  busy = signal(false);

  mode: 'upload' | 'existing' = 'upload';
  title = '';
  description = '';
  pdf: File | null = null;
  cover: File | null = null;
  quizTitle = '';
  difficulty: Difficulty = 'MOYEN';
  count = 10;

  ngOnInit() {
    this.api.myCourses().subscribe((list) => {
      this.courses.set(list);
      const preset = list.find((c) => String(c.id) === this.course());
      if (preset) {
        this.mode = 'existing';
        this.selectedCourse.set(preset);
      }
    });
  }

  upload(stepper: { next: () => void }) {
    if (!this.pdf) return;
    this.busy.set(true);
    this.api.uploadCourse(this.title.trim(), this.description, this.pdf, this.cover).subscribe({
      next: (course) => {
        this.busy.set(false);
        this.courses.update((l) => [course, ...l]);
        this.selectedCourse.set(course);
        this.snack.open(`Cours enregistré : ${course.pageCount} page(s) lues`);
        setTimeout(() => stepper.next());
      },
      error: (err) => {
        this.busy.set(false);
        this.snack.open(errorMessage(err), 'OK');
      },
    });
  }

  generate() {
    const course = this.selectedCourse();
    if (!course) return;
    this.busy.set(true);
    this.api.generateQuiz(course.id, this.difficulty, this.count, this.quizTitle).subscribe({
      next: () => {
        // Le serveur a répondu 202 immédiatement : la génération continue en arrière-plan
        this.snack.open("Demande prise en compte ✔ L'IA prépare le brouillon, vous serez notifié dès qu'il sera prêt.", 'OK', { duration: 6000 });
        this.router.navigateByUrl('/prof/quiz');
      },
      error: (err) => {
        this.busy.set(false);
        this.snack.open(errorMessage(err), 'OK');
      },
    });
  }
}
