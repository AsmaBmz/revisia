import { Injectable, inject, signal } from '@angular/core';
import { MatSnackBar } from '@angular/material/snack-bar';
import { Router } from '@angular/router';
import { Subscription, interval, startWith, switchMap, catchError, of } from 'rxjs';
import { ApiService } from './api.service';

/**
 * Notifie l'enseignant quand un brouillon de quiz est prêt :
 * interroge /api/quizzes/notifications toutes les 5 secondes et affiche un snackbar.
 */
@Injectable({ providedIn: 'root' })
export class NotificationService {
  private api = inject(ApiService);
  private snack = inject(MatSnackBar);
  private router = inject(Router);
  private sub?: Subscription;

  /** Incrémenté à chaque notification : les pages peuvent l'observer pour se rafraîchir. */
  readonly tick = signal(0);

  start() {
    if (this.sub) return;
    this.sub = interval(5000)
      .pipe(
        startWith(0),
        switchMap(() => this.api.notifications().pipe(catchError(() => of([]))))
      )
      .subscribe((list) => {
        for (const quiz of list) {
          this.tick.update((v) => v + 1);
          if (quiz.status === 'DRAFT') {
            this.snack
              .open(`✨ Le brouillon « ${quiz.title} » est prêt (${quiz.questionCount} questions)`, 'Relire', {
                duration: 10000,
              })
              .onAction()
              .subscribe(() => this.router.navigate(['/prof/quiz', quiz.id, 'relecture']));
          } else {
            this.snack.open(`La génération de « ${quiz.title} » a échoué`, 'OK', { duration: 10000 });
          }
        }
      });
  }

  stop() {
    this.sub?.unsubscribe();
    this.sub = undefined;
  }
}
