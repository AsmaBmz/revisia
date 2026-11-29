import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, throwError } from 'rxjs';
import { AuthService } from './auth.service';

/** Ajoute "Authorization: Bearer <jwt>" à chaque requête et déconnecte en cas de 401. */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthService);
  const token = auth.token;
  const request = token ? req.clone({ setHeaders: { Authorization: `Bearer ${token}` } }) : req;

  return next(request).pipe(
    catchError((err: HttpErrorResponse) => {
      if (err.status === 401 && token) {
        auth.logout();
      }
      return throwError(() => err);
    })
  );
};

/** Extrait un message lisible d'une erreur HTTP renvoyée par le backend. */
export function errorMessage(err: unknown): string {
  if (err instanceof HttpErrorResponse) {
    if (err.status === 0) return 'Serveur injoignable. Le backend est-il démarré ?';
    if (err.status === 503) return 'Service momentanément indisponible, réessayez dans quelques secondes.';
    return err.error?.error ?? `Erreur ${err.status}`;
  }
  return 'Une erreur inattendue est survenue';
}
