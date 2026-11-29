package com.revisia.quiz.service;

import com.revisia.common.ApiException;
import com.revisia.quiz.client.CourseClient;
import com.revisia.quiz.dto.QuizDtos.*;
import com.revisia.quiz.model.Question;
import com.revisia.quiz.model.Quiz;
import com.revisia.quiz.model.QuizStatus;
import com.revisia.quiz.repository.QuizRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class QuizService {

    private final QuizRepository quizzes;
    private final CourseClient courseClient;
    private final QuizGenerationService generation;

    public QuizService(QuizRepository quizzes, CourseClient courseClient, QuizGenerationService generation) {
        this.quizzes = quizzes;
        this.courseClient = courseClient;
        this.generation = generation;
    }

    /**
     * Étape 1-2 du scénario enseignant : on enregistre le quiz en statut GENERATING,
     * on lance la génération en arrière-plan et on répond immédiatement.
     */
    public QuizSummary requestGeneration(GenerateQuizRequest req, Long teacherId, String teacherName) {
        CourseClient.CourseContent course = courseClient.get(req.courseId());
        if (!teacherId.equals(course.teacherId())) {
            throw ApiException.forbidden("Ce cours ne vous appartient pas");
        }
        Quiz quiz = new Quiz();
        quiz.setTitle(req.title() == null || req.title().isBlank() ? "Quiz - " + course.title() : req.title().trim());
        quiz.setCourseId(course.id());
        quiz.setCourseTitle(course.title());
        quiz.setTeacherId(teacherId);
        quiz.setTeacherName(teacherName);
        quiz.setDifficulty(req.difficulty());
        quiz.setRequestedCount(req.questionCount());
        quiz.setStatus(QuizStatus.GENERATING);
        quizzes.save(quiz);

        generation.generate(quiz.getId(), course.text()); // @Async : ne bloque pas
        return QuizSummary.of(quiz);
    }

    @Transactional(readOnly = true)
    public List<QuizSummary> teacherQuizzes(Long teacherId) {
        return quizzes.findByTeacherIdOrderByCreatedAtDesc(teacherId).stream().map(QuizSummary::of).toList();
    }

    @Transactional(readOnly = true)
    public List<QuizSummary> publishedQuizzes() {
        return quizzes.findByStatusOrderByPublishedAtDesc(QuizStatus.PUBLISHED).stream().map(QuizSummary::of).toList();
    }

    /** Notifications : brouillons prêts (ou échecs) que l'enseignant n'a pas encore vus. */
    @Transactional
    public List<QuizSummary> pendingNotifications(Long teacherId) {
        List<Quiz> ready = quizzes.findByTeacherIdAndReadyNotifiedFalse(teacherId);
        ready.forEach(q -> q.setReadyNotified(true));
        return ready.stream().map(QuizSummary::of).toList();
    }

    /** Détail d'un quiz : complet pour l'enseignant propriétaire, sans les réponses pour un étudiant. */
    @Transactional(readOnly = true)
    public QuizDetail detail(Long quizId, Long userId, boolean teacher) {
        Quiz q = find(quizId);
        if (teacher) {
            checkOwner(q, userId);
            return new QuizDetail(QuizSummary.of(q), q.getQuestions().stream().map(QuestionDto::full).toList());
        }
        if (q.getStatus() != QuizStatus.PUBLISHED) {
            throw ApiException.notFound("Quiz introuvable");
        }
        return new QuizDetail(QuizSummary.of(q), q.getQuestions().stream().map(QuestionDto::hidden).toList());
    }

    /** Version complète pour les autres microservices (attempt-service, ai-service). */
    @Transactional(readOnly = true)
    public QuizDetail internalDetail(Long quizId) {
        Quiz q = find(quizId);
        return new QuizDetail(QuizSummary.of(q), q.getQuestions().stream().map(QuestionDto::full).toList());
    }

    @Transactional(readOnly = true)
    public List<QuizDetail> internalPublished() {
        return quizzes.findByStatusOrderByPublishedAtDesc(QuizStatus.PUBLISHED).stream()
                .map(q -> new QuizDetail(QuizSummary.of(q), q.getQuestions().stream().map(QuestionDto::full).toList()))
                .toList();
    }

    // ---------- Relecture par l'enseignant ----------

    @Transactional
    public QuestionDto updateQuestion(Long quizId, Long questionId, QuestionRequest req, Long teacherId) {
        Quiz quiz = editable(quizId, teacherId);
        Question question = quiz.getQuestions().stream().filter(x -> x.getId().equals(questionId)).findFirst()
                .orElseThrow(() -> ApiException.notFound("Question introuvable"));
        apply(question, req);
        return QuestionDto.full(question);
    }

    @Transactional
    public QuestionDto addQuestion(Long quizId, QuestionRequest req, Long teacherId) {
        Quiz quiz = editable(quizId, teacherId);
        Question question = new Question();
        apply(question, req);
        quiz.addQuestion(question);
        quizzes.saveAndFlush(quiz);
        return QuestionDto.full(question);
    }

    @Transactional
    public void deleteQuestion(Long quizId, Long questionId, Long teacherId) {
        Quiz quiz = editable(quizId, teacherId);
        boolean removed = quiz.getQuestions().removeIf(x -> x.getId().equals(questionId));
        if (!removed) throw ApiException.notFound("Question introuvable");
        for (int i = 0; i < quiz.getQuestions().size(); i++) {
            quiz.getQuestions().get(i).setPosition(i + 1);
        }
    }

    @Transactional
    public QuizSummary rename(Long quizId, String title, Long teacherId) {
        Quiz quiz = editable(quizId, teacherId);
        if (title == null || title.isBlank()) throw ApiException.badRequest("Titre obligatoire");
        quiz.setTitle(title.trim());
        return QuizSummary.of(quiz);
    }

    /** Étape 4 : publication explicite par l'enseignant. */
    @Transactional
    public QuizSummary publish(Long quizId, Long teacherId) {
        Quiz quiz = editable(quizId, teacherId);
        if (quiz.getQuestions().isEmpty()) {
            throw ApiException.badRequest("Impossible de publier un quiz sans question");
        }
        quiz.setStatus(QuizStatus.PUBLISHED);
        quiz.setPublishedAt(LocalDateTime.now());
        return QuizSummary.of(quiz);
    }

    @Transactional
    public void delete(Long quizId, Long teacherId) {
        Quiz quiz = find(quizId);
        checkOwner(quiz, teacherId);
        quizzes.delete(quiz);
    }

    // ---------- utilitaires ----------

    private void apply(Question q, QuestionRequest req) {
        if (req.correctIndex() >= req.options().size()) {
            throw ApiException.badRequest("La bonne réponse doit faire partie des propositions");
        }
        q.setText(req.text().trim());
        q.setOptions(new java.util.ArrayList<>(req.options().stream().map(String::trim).toList()));
        q.setCorrectIndex(req.correctIndex());
        q.setExplanation(req.explanation());
        q.setEditedByTeacher(true);
    }

    private Quiz find(Long id) {
        return quizzes.findById(id).orElseThrow(() -> ApiException.notFound("Quiz introuvable"));
    }

    private void checkOwner(Quiz q, Long teacherId) {
        if (!q.getTeacherId().equals(teacherId)) {
            throw ApiException.forbidden("Ce quiz ne vous appartient pas");
        }
    }

    private Quiz editable(Long quizId, Long teacherId) {
        Quiz q = find(quizId);
        checkOwner(q, teacherId);
        if (q.getStatus() == QuizStatus.PUBLISHED) {
            throw new ApiException(HttpStatus.CONFLICT, "Un quiz publié ne peut plus être modifié");
        }
        if (q.getStatus() == QuizStatus.GENERATING) {
            throw new ApiException(HttpStatus.CONFLICT, "La génération est encore en cours");
        }
        return q;
    }
}
