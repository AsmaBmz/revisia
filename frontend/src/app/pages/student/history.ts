import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatIconModule } from '@angular/material/icon';
import { MatTableModule } from '@angular/material/table';
import { ApiService } from '../../core/api.service';
import { AttemptSummary } from '../../core/models';

@Component({
  selector: 'app-history',
  imports: [RouterLink, DatePipe, DecimalPipe, MatCardModule, MatTableModule, MatButtonModule, MatIconModule],
  template: `
    <div class="page-head">
      <div>
        <h1>Mes résultats</h1>
        <p class="muted">Historique de vos tentatives.</p>
      </div>
    </div>

    @if (attempts().length) {
      <div class="kpis">
        <div class="kpi"><mat-icon>assignment_turned_in</mat-icon><span class="kpi-value">{{ attempts().length }}</span><span class="kpi-label">tentatives</span></div>
        <div class="kpi"><mat-icon>grade</mat-icon><span class="kpi-value">{{ average() | number: '1.1-2' }}<small>/20</small></span><span class="kpi-label">moyenne</span></div>
        <div class="kpi"><mat-icon>emoji_events</mat-icon><span class="kpi-value">{{ best() | number: '1.0-2' }}<small>/20</small></span><span class="kpi-label">meilleure note</span></div>
      </div>
      <mat-card appearance="outlined">
        <table mat-table [dataSource]="attempts()" class="full">
          <ng-container matColumnDef="quiz">
            <th mat-header-cell *matHeaderCellDef>Quiz</th>
            <td mat-cell *matCellDef="let a">{{ a.quizTitle }}</td>
          </ng-container>
          <ng-container matColumnDef="score">
            <th mat-header-cell *matHeaderCellDef>Note</th>
            <td mat-cell *matCellDef="let a"><span class="score-pill" [class.low]="a.score < 10">{{ a.score | number: '1.0-2' }}/20</span></td>
          </ng-container>
          <ng-container matColumnDef="date">
            <th mat-header-cell *matHeaderCellDef>Date</th>
            <td mat-cell *matCellDef="let a">{{ a.submittedAt | date: 'd MMM yyyy, HH:mm' }}</td>
          </ng-container>
          <ng-container matColumnDef="action">
            <th mat-header-cell *matHeaderCellDef></th>
            <td mat-cell *matCellDef="let a"><a mat-button [routerLink]="['/etudiant/resultat', a.id]">Détail</a></td>
          </ng-container>
          <tr mat-header-row *matHeaderRowDef="columns"></tr>
          <tr mat-row *matRowDef="let row; columns: columns"></tr>
        </table>
      </mat-card>
    } @else {
      <div class="empty"><img src="empty.svg" alt="" width="160" /><p>Vous n'avez encore passé aucun quiz.</p>
        <a mat-flat-button routerLink="/etudiant/quiz">Voir les quiz</a></div>
    }
  `,
})
export class History {
  attempts = signal<AttemptSummary[]>([]);
  columns = ['quiz', 'score', 'date', 'action'];
  average = computed(() => this.attempts().reduce((s, a) => s + a.score, 0) / Math.max(1, this.attempts().length));
  best = computed(() => Math.max(0, ...this.attempts().map((a) => a.score)));

  constructor() {
    inject(ApiService).myAttempts().subscribe((l) => this.attempts.set(l));
  }
}
