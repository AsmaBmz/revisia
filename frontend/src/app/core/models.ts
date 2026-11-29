// Types TypeScript qui reflètent les DTO JSON renvoyés par les microservices.

export type Role = 'TEACHER' | 'STUDENT';
export type Difficulty = 'FACILE' | 'MOYEN' | 'DIFFICILE';
export type QuizStatus = 'GENERATING' | 'DRAFT' | 'PUBLISHED' | 'FAILED';

export interface User {
  id: number;
  firstName: string;
  lastName: string;
  email: string;
  role: Role;
  program?: string;
}

export interface AuthResponse {
  token: string;
  user: User;
}

export interface Course {
  id: number;
  title: string;
  description?: string;
  teacherId: number;
  teacherName: string;
  originalFileName: string;
  pageCount: number;
  textLength: number;
  coverUrl: string;
  pdfUrl: string;
  createdAt: string;
}

export interface QuizSummary {
  id: number;
  title: string;
  courseId: number;
  courseTitle: string;
  teacherId: number;
  teacherName: string;
  difficulty: Difficulty;
  requestedCount: number;
  questionCount: number;
  status: QuizStatus;
  aiModel?: string;
  errorMessage?: string;
  coverUrl: string;
  createdAt: string;
  publishedAt?: string;
}

export interface Question {
  id: number;
  position: number;
  text: string;
  options: string[];
  correctIndex: number | null;
  explanation: string | null;
  editedByTeacher: boolean;
}

export interface QuizDetail {
  quiz: QuizSummary;
  questions: Question[];
}

export interface QuestionRequest {
  text: string;
  options: string[];
  correctIndex: number;
  explanation: string;
}

export interface AttemptSummary {
  id: number;
  quizId: number;
  quizTitle: string;
  courseId: number;
  score: number;
  correctCount: number;
  total: number;
  submittedAt: string;
}

export interface AnswerResult {
  questionId: number;
  position: number;
  questionText: string;
  options: string[];
  chosenIndex: number;
  correctIndex: number;
  correct: boolean;
  explanation: string;
}

export interface AttemptResult {
  attempt: AttemptSummary;
  answers: AnswerResult[];
}

export interface QuizStats {
  quizId: string;
  quizTitle: string | null;
  attemptsCount: number;
  studentsCount: number;
  averageScore: number;
  bestScore: number;
  worstScore: number;
  successRate: number;
  distribution: { label: string; count: number }[];
  mostMissed: { questionId: string; position: number; questionText: string; answers: number; misses: number; missRate: number }[];
  recentAttempts: { id: string; studentName: string; score: number; correctCount: number; total: number; submittedAt: string }[];
}

export const DIFFICULTY_LABELS: Record<Difficulty, string> = {
  FACILE: 'Facile',
  MOYEN: 'Moyen',
  DIFFICILE: 'Difficile',
};
