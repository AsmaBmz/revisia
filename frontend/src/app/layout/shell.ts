import { Component, OnDestroy, OnInit, computed, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { MatToolbarModule } from '@angular/material/toolbar';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatMenuModule } from '@angular/material/menu';
import { AuthService } from '../core/auth.service';
import { NotificationService } from '../core/notification.service';

/** Mise en page commune : barre de navigation (selon le rôle) + contenu de la page. */
@Component({
  selector: 'app-shell',
  imports: [RouterOutlet, RouterLink, RouterLinkActive, MatToolbarModule, MatButtonModule, MatIconModule, MatMenuModule],
  template: `
    <mat-toolbar class="topbar">
      <a class="brand" [routerLink]="auth.home()">
        <img src="logo.svg" alt="" width="32" height="32" />
        <span>Révis<b>IA</b></span>
      </a>
      <nav class="nav">
        @for (link of links(); track link.path) {
          <a mat-button [routerLink]="link.path" routerLinkActive="active" [routerLinkActiveOptions]="{ exact: link.exact }">
            <mat-icon>{{ link.icon }}</mat-icon><span class="nav-label">{{ link.label }}</span>
          </a>
        }
      </nav>
      <span class="spacer"></span>
      <button mat-button [matMenuTriggerFor]="menu" class="user-btn">
        <span class="avatar">{{ initials() }}</span>
        <span class="nav-label">{{ auth.user()?.firstName }}</span>
      </button>
      <mat-menu #menu="matMenu">
        <div class="menu-user">
          <strong>{{ auth.user()?.firstName }} {{ auth.user()?.lastName }}</strong>
          <span class="muted small">{{ auth.isTeacher() ? 'Enseignant' : 'Étudiant' }} · {{ auth.user()?.email }}</span>
        </div>
        <button mat-menu-item (click)="auth.logout()"><mat-icon>logout</mat-icon> Se déconnecter</button>
      </mat-menu>
    </mat-toolbar>
    <main class="page">
      <router-outlet />
    </main>
  `,
})
export class Shell implements OnInit, OnDestroy {
  auth = inject(AuthService);
  private notifications = inject(NotificationService);

  initials = computed(() => {
    const u = this.auth.user();
    return u ? (u.firstName[0] + u.lastName[0]).toUpperCase() : '?';
  });

  links = computed(() =>
    this.auth.isTeacher()
      ? [
          { path: '/prof/quiz', label: 'Mes quiz', icon: 'quiz', exact: true },
          { path: '/prof/quiz/nouveau', label: 'Nouveau quiz', icon: 'add_circle', exact: true },
          { path: '/prof/cours', label: 'Mes cours', icon: 'menu_book', exact: true },
          { path: '/prof/tableau-de-bord', label: 'Tableau de bord', icon: 'insights', exact: true },
        ]
      : [
          { path: '/etudiant/quiz', label: 'Quiz disponibles', icon: 'school', exact: true },
          { path: '/etudiant/historique', label: 'Mes résultats', icon: 'history', exact: true },
        ]
  );

  ngOnInit() {
    if (this.auth.isTeacher()) this.notifications.start();
  }

  ngOnDestroy() {
    this.notifications.stop();
  }
}
