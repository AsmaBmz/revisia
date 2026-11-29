import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { AuthService } from '../../core/auth.service';
import { errorMessage } from '../../core/auth.interceptor';

@Component({
  selector: 'app-login',
  imports: [ReactiveFormsModule, RouterLink, MatCardModule, MatFormFieldModule, MatInputModule, MatButtonModule, MatIconModule, MatProgressBarModule],
  template: `
    <div class="auth-page">
      <section class="auth-hero">
        <div class="brand big"><img src="logo.svg" alt="" width="44" height="44" /><span>Révis<b>IA</b></span></div>
        <h1>Révisez avec des quiz générés par l'IA, validés par vos enseignants.</h1>
        <p>L'IA propose, l'enseignant décide : aucune question n'arrive aux étudiants sans validation.</p>
        <img class="hero-img" src="hero.svg" alt="Illustration : un cours PDF transformé en quiz par l'IA" />
      </section>

      <mat-card class="auth-card" appearance="outlined">
        @if (loading()) { <mat-progress-bar mode="indeterminate" /> }
        <mat-card-content>
          <h2>Connexion</h2>
          <form [formGroup]="form" (ngSubmit)="submit()">
            <mat-form-field appearance="outline" class="full">
              <mat-label>E-mail</mat-label>
              <input matInput type="email" formControlName="email" autocomplete="username" />
              <mat-icon matSuffix>mail</mat-icon>
            </mat-form-field>
            <mat-form-field appearance="outline" class="full">
              <mat-label>Mot de passe</mat-label>
              <input matInput [type]="hide() ? 'password' : 'text'" formControlName="password" autocomplete="current-password" />
              <button mat-icon-button matSuffix type="button" (click)="hide.set(!hide())" [attr.aria-label]="hide() ? 'Afficher' : 'Masquer'">
                <mat-icon>{{ hide() ? 'visibility' : 'visibility_off' }}</mat-icon>
              </button>
            </mat-form-field>
            @if (error()) { <p class="error">{{ error() }}</p> }
            <button mat-flat-button class="full big-btn" [disabled]="form.invalid || loading()">Se connecter</button>
          </form>

          <p class="muted small center">Comptes de démonstration (mot de passe : <code>password</code>)</p>
          <div class="demo-accounts">
            <button mat-stroked-button (click)="demo('prof@revisia.dz')"><mat-icon>co_present</mat-icon> Enseignant</button>
            <button mat-stroked-button (click)="demo('etudiant@revisia.dz')"><mat-icon>school</mat-icon> Étudiant</button>
          </div>
          <p class="center">Pas encore de compte ? <a routerLink="/inscription">Créer un compte</a></p>
        </mat-card-content>
      </mat-card>
    </div>
  `,
})
export class Login {
  private auth = inject(AuthService);
  private router = inject(Router);

  form = inject(FormBuilder).nonNullable.group({
    email: ['', [Validators.required, Validators.email]],
    password: ['', Validators.required],
  });
  hide = signal(true);
  loading = signal(false);
  error = signal<string | null>(null);

  demo(email: string) {
    this.form.setValue({ email, password: 'password' });
    this.submit();
  }

  submit() {
    if (this.form.invalid) return;
    this.loading.set(true);
    this.error.set(null);
    const { email, password } = this.form.getRawValue();
    this.auth.login(email, password).subscribe({
      next: () => this.router.navigateByUrl(this.auth.home()),
      error: (err) => {
        this.error.set(errorMessage(err));
        this.loading.set(false);
      },
    });
  }
}
