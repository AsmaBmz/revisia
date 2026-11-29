import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { map, Observable } from 'rxjs';
import {
  AttemptResult, AttemptSummary, Course, Difficulty, Question, QuestionRequest,
  QuizDetail, QuizStats, QuizSummary,
} from './models';

/** Appels REST vers les microservices (via le gateway, proxifié par "ng serve" sur /api). */
@Injectable({ providedIn: 'root' })
export class ApiService {
  private http = inject(HttpClient);

  // ----- course-service -----
  myCourses() {
    return this.http.get<Course[]>('/api/courses/mine');
  }

  uploadCourse(title: string, description: string, pdf: File, cover?: File | null) {
    const form = new FormData();
    form.append('title', title);
    form.append('description', description ?? '');
    form.append('pdf', pdf);
    if (cover) form.append('cover', cover);
    return this.http.post<Course>('/api/courses', form);
  }

  // ----- quiz-service -----
  generateQuiz(courseId: number, difficulty: Difficulty, questionCount: number, title?: string) {
    return this.http.post<QuizSummary>('/api/quizzes/generate', { courseId, difficulty, questionCount, title });
  }

  myQuizzes() {
    return this.http.get<QuizSummary[]>('/api/quizzes/mine');
  }

  notifications() {
    return this.http.get<QuizSummary[]>('/api/quizzes/notifications');
  }

  publishedQuizzes() {
    return this.http.get<QuizSummary[]>('/api/quizzes/published');
  }

  quiz(id: number) {
    return this.http.get<QuizDetail>(`/api/quizzes/${id}`);
  }

  renameQuiz(id: number, title: string) {
    return this.http.put<QuizSummary>(`/api/quizzes/${id}/title`, { title });
  }

  addQuestion(quizId: number, q: QuestionRequest) {
    return this.http.post<Question>(`/api/quizzes/${quizId}/questions`, q);
  }

  updateQuestion(quizId: number, questionId: number, q: QuestionRequest) {
    return this.http.put<Question>(`/api/quizzes/${quizId}/questions/${questionId}`, q);
  }

  deleteQuestion(quizId: number, questionId: number) {
    return this.http.delete<void>(`/api/quizzes/${quizId}/questions/${questionId}`);
  }

  publish(quizId: number) {
    return this.http.post<QuizSummary>(`/api/quizzes/${quizId}/publish`, {});
  }

  deleteQuiz(quizId: number) {
    return this.http.delete<void>(`/api/quizzes/${quizId}`);
  }

  // ----- attempt-service (REST) -----
  submitAttempt(quizId: number, answers: { questionId: number; chosenIndex: number | null }[]) {
    return this.http.post<AttemptResult>('/api/attempts', { quizId, answers });
  }

  myAttempts() {
    return this.http.get<AttemptSummary[]>('/api/attempts/mine');
  }

  attempt(id: number) {
    return this.http.get<AttemptResult>(`/api/attempts/${id}`);
  }

  // ----- attempt-service (GraphQL) : tableau de bord enseignant -----
  quizzesStats(quizIds: number[]): Observable<QuizStats[]> {
    const query = `
      query Stats($ids: [ID!]!) {
        quizzesStats(quizIds: $ids) {
          quizId quizTitle attemptsCount studentsCount averageScore bestScore worstScore successRate
          distribution { label count }
          mostMissed(limit: 5) { questionId position questionText answers misses missRate }
          recentAttempts(limit: 8) { id studentName score correctCount total submittedAt }
        }
      }`;
    return this.http
      .post<{ data: { quizzesStats: QuizStats[] } }>('/api/stats/graphql', { query, variables: { ids: quizIds } })
      .pipe(map((res) => res.data.quizzesStats));
  }
}
