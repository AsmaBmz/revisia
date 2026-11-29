import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { Observable, tap } from 'rxjs';
import { AuthResponse, Role, User } from './models';

const STORAGE_KEY = 'revisia.session';

/** Gère la session : jeton JWT + utilisateur courant (persistés dans le localStorage). */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private http = inject(HttpClient);
  private router = inject(Router);

  private session = signal<AuthResponse | null>(this.restore());

  readonly user = computed(() => this.session()?.user ?? null);
  readonly isTeacher = computed(() => this.user()?.role === 'TEACHER');

  get token(): string | null {
    return this.session()?.token ?? null;
  }

  login(email: string, password: string): Observable<AuthResponse> {
    return this.http
      .post<AuthResponse>('/api/auth/login', { email, password })
      .pipe(tap((res) => this.save(res)));
  }

  register(data: { firstName: string; lastName: string; email: string; password: string; role: Role; program?: string }) {
    return this.http.post<AuthResponse>('/api/auth/register', data).pipe(tap((res) => this.save(res)));
  }

  logout(): void {
    localStorage.removeItem(STORAGE_KEY);
    this.session.set(null);
    this.router.navigateByUrl('/login');
  }

  /** Page d'accueil selon le rôle. */
  home(): string {
    return this.isTeacher() ? '/prof/quiz' : '/etudiant/quiz';
  }

  private save(res: AuthResponse) {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(res));
    this.session.set(res);
  }

  private restore(): AuthResponse | null {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      if (!raw) return null;
      const session = JSON.parse(raw) as AuthResponse;
      // Vérifie l'expiration du JWT (champ "exp" de la charge utile)
      const payload = JSON.parse(atob(session.token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/')));
      return payload.exp * 1000 > Date.now() ? session : null;
    } catch {
      return null;
    }
  }
}
