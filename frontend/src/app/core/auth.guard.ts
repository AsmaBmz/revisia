import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from './auth.service';
import { Role } from './models';

/** Protège une route : l'utilisateur doit être connecté et avoir le bon rôle. */
export function roleGuard(role: Role): CanActivateFn {
  return () => {
    const auth = inject(AuthService);
    const router = inject(Router);
    const user = auth.user();
    if (!user) return router.parseUrl('/login');
    if (user.role !== role) return router.parseUrl(auth.home());
    return true;
  };
}

/** Redirige un utilisateur déjà connecté vers son accueil (pages login / inscription). */
export const guestGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  return auth.user() ? inject(Router).parseUrl(auth.home()) : true;
};
