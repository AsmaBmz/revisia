import { inject } from '@angular/core';
import { Routes } from '@angular/router';
import { guestGuard, roleGuard } from './core/auth.guard';
import { AuthService } from './core/auth.service';
import { Shell } from './layout/shell';

// Chaque page est chargée à la demande (lazy loading) pour alléger le chargement initial.
export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: () => inject(AuthService).home() },
  { path: 'login', canActivate: [guestGuard], loadComponent: () => import('./pages/auth/login').then((m) => m.Login) },
  { path: 'inscription', canActivate: [guestGuard], loadComponent: () => import('./pages/auth/register').then((m) => m.Register) },
  {
    path: 'prof',
    component: Shell,
    canActivate: [roleGuard('TEACHER')],
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'quiz' },
      { path: 'quiz', loadComponent: () => import('./pages/teacher/teacher-quizzes').then((m) => m.TeacherQuizzes) },
      { path: 'quiz/nouveau', loadComponent: () => import('./pages/teacher/new-quiz').then((m) => m.NewQuiz) },
      { path: 'quiz/:id/relecture', loadComponent: () => import('./pages/teacher/review-quiz').then((m) => m.ReviewQuiz) },
      { path: 'cours', loadComponent: () => import('./pages/teacher/courses').then((m) => m.Courses) },
      { path: 'tableau-de-bord', loadComponent: () => import('./pages/teacher/dashboard').then((m) => m.Dashboard) },
    ],
  },
  {
    path: 'etudiant',
    component: Shell,
    canActivate: [roleGuard('STUDENT')],
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'quiz' },
      { path: 'quiz', loadComponent: () => import('./pages/student/student-quizzes').then((m) => m.StudentQuizzes) },
      { path: 'quiz/:id', loadComponent: () => import('./pages/student/take-quiz').then((m) => m.TakeQuiz) },
      { path: 'resultat/:id', loadComponent: () => import('./pages/student/result').then((m) => m.Result) },
      { path: 'historique', loadComponent: () => import('./pages/student/history').then((m) => m.History) },
    ],
  },
  { path: '**', redirectTo: '' },
];
