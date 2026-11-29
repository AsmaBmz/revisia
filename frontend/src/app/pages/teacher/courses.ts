import { DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatIconModule } from '@angular/material/icon';
import { ApiService } from '../../core/api.service';
import { AuthService } from '../../core/auth.service';
import { Course } from '../../core/models';

@Component({
  selector: 'app-courses',
  imports: [RouterLink, DatePipe, MatCardModule, MatButtonModule, MatIconModule],
  template: `
    <div class="page-head">
      <div>
        <h1>Mes cours</h1>
        <p class="muted">Les cours déposés (PDF) à partir desquels l'IA génère les quiz.</p>
      </div>
      <a mat-flat-button routerLink="/prof/quiz/nouveau"><mat-icon>upload_file</mat-icon> Déposer un cours</a>
    </div>
    <div class="grid">
      @for (c of courses(); track c.id) {
        <mat-card appearance="outlined" class="quiz-card">
          <div class="cover"><img [src]="c.coverUrl" [alt]="'Couverture : ' + c.title" loading="lazy" /></div>
          <mat-card-content>
            <h3 class="quiz-title">{{ c.title }}</h3>
            <p class="muted small">{{ c.description }}</p>
            <p class="muted small">
              <mat-icon inline>picture_as_pdf</mat-icon> {{ c.pageCount }} page(s) · {{ c.textLength }} caractères ·
              {{ c.createdAt | date: 'd MMM yyyy' }}
            </p>
          </mat-card-content>
          <mat-card-actions align="end">
            <a mat-button [href]="c.pdfUrl + '?token=' + auth.token" target="_blank" rel="noopener"><mat-icon>visibility</mat-icon> PDF</a>
            <a mat-flat-button routerLink="/prof/quiz/nouveau" [queryParams]="{ course: c.id }"><mat-icon>auto_awesome</mat-icon> Générer un quiz</a>
          </mat-card-actions>
        </mat-card>
      } @empty {
        <div class="empty"><img src="empty.svg" alt="" width="160" /><p>Aucun cours déposé.</p></div>
      }
    </div>
  `,
})
export class Courses {
  auth = inject(AuthService);
  courses = signal<Course[]>([]);

  constructor() {
    inject(ApiService).myCourses().subscribe((l) => this.courses.set(l));
  }
}
