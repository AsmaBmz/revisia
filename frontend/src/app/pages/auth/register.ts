import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatButtonToggleModule } from '@angular/material/button-toggle';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { AuthService } from '../../core/auth.service';
import { errorMessage } from '../../core/auth.interceptor';
import { Role } from '../../core/models';

@Component({
  selector: 'app-register',
  imports: [ReactiveFormsModule, RouterLink, MatCardModule, MatFormFieldModule, MatInputModule, MatButtonModule, MatButtonToggleModule, MatIconModule, MatSelectModule],
  template: `
    <div class="auth-page single">
      <mat-card class="auth-card" appearance="outlined">
        <mat-card-content>
          <div class="brand big center-row"><img src="logo.svg" alt="" width="40" height="40" /><span>Révis<b>IA</b></span></div>
          <h2>Créer un compte</h2>
          <form [formGroup]="form" (ngSubmit)="submit()">
            <p class="muted small">Je suis :</p>
            <mat-button-toggle-group formControlName="role" class="full role-toggle">
              <mat-button-toggle value="STUDENT"><mat-icon>school</mat-icon> Étudiant</mat-button-toggle>
              <mat-button-toggle value="TEACHER"><mat-icon>co_present</mat-icon> Enseignant</mat-button-toggle>
            </mat-button-toggle-group>
            <div class="row2">
              <mat-form-field appearance="outline"><mat-label>Prénom</mat-label><input matInput formControlName="firstName" /></mat-form-field>
              <mat-form-field appearance="outline"><mat-label>Nom</mat-label><input matInput formControlName="lastName" /></mat-form-field>
            </div>
            <mat-form-field appearance="outline" class="full"><mat-label>E-mail</mat-label><input matInput type="email" formControlName="email" /></mat-form-field>
            <mat-form-field appearance="outline" class="full">
              <mat-label>Mot de passe</mat-label>
              <input matInput type="password" formControlName="password" />
              <mat-hint>6 caractères minimum</mat-hint>
            </mat-form-field>
            @if (form.controls.role.value === 'STUDENT') {
              <mat-form-field appearance="outline" class="full">
                <mat-label>Parcours</mat-label>
                <mat-select formControlName="program">
                  @for (p of programs; track p) { <mat-option [value]="p">{{ p }}</mat-option> }
                </mat-select>
              </mat-form-field>
            }
            @if (error()) { <p class="error">{{ error() }}</p> }
            <button mat-flat-button class="full big-btn" [disabled]="form.invalid || loading()">Créer mon compte</button>
          </form>
          <p class="center">Déjà inscrit ? <a routerLink="/login">Se connecter</a></p>
        </mat-card-content>
      </mat-card>
    </div>
  `,
})
export class Register {
  private auth = inject(AuthService);
  private router = inject(Router);

  programs = ['Licence 2 Informatique', 'Licence 3 Informatique', 'Master 1 Génie Logiciel', "Master 1 Systèmes d'Information", 'Master 2 Intelligence Artificielle'];
  form = inject(FormBuilder).nonNullable.group({
    role: ['STUDENT' as Role, Validators.required],
    firstName: ['', Validators.required],
    lastName: ['', Validators.required],
    email: ['', [Validators.required, Validators.email]],
    password: ['', [Validators.required, Validators.minLength(6)]],
    program: [''],
  });
  loading = signal(false);
  error = signal<string | null>(null);

  submit() {
    if (this.form.invalid) return;
    this.loading.set(true);
    this.auth.register(this.form.getRawValue()).subscribe({
      next: () => this.router.navigateByUrl(this.auth.home()),
      error: (err) => {
        this.error.set(errorMessage(err));
        this.loading.set(false);
      },
    });
  }
}
