package com.revisia.attempt.service;

import com.revisia.attempt.client.QuizClient;
import com.revisia.attempt.dto.AttemptDtos.*;
import com.revisia.attempt.model.Attempt;
import com.revisia.attempt.model.AttemptAnswer;
import com.revisia.attempt.repository.AttemptRepository;
import com.revisia.common.ApiException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class AttemptService {

    private final AttemptRepository attempts;
    private final QuizClient quizClient;

    public AttemptService(AttemptRepository attempts, QuizClient quizClient) {
        this.attempts = attempts;
        this.quizClient = quizClient;
    }

    /**
     * Correction côté serveur : on récupère le quiz complet (avec les bonnes réponses)
     * auprès de quiz-service, on compare, on enregistre et on renvoie la note immédiatement.
     */
    @Transactional
    public AttemptResult submit(SubmitAttemptRequest req, Long studentId, String studentName) {
        QuizClient.QuizDetail quiz = quizClient.quiz(req.quizId());
        if (!"PUBLISHED".equals(quiz.quiz().status())) {
            throw ApiException.badRequest("Ce quiz n'est pas publié");
        }
        Map<Long, Integer> chosen = req.answers().stream()
                .filter(a -> a.chosenIndex() != null)
                .collect(Collectors.toMap(AnswerRequest::questionId, AnswerRequest::chosenIndex, (a, b) -> b));

        Attempt attempt = grade(quiz, chosen, studentId, studentName, LocalDateTime.now());
        attempts.save(attempt);
        return toResult(attempt);
    }

    /** Logique de correction réutilisée aussi par le générateur de données de test. */
    public Attempt grade(QuizClient.QuizDetail quiz, Map<Long, Integer> chosen, Long studentId, String studentName,
                         LocalDateTime when) {
        Attempt attempt = new Attempt();
        attempt.setQuizId(quiz.quiz().id());
        attempt.setQuizTitle(quiz.quiz().title());
        attempt.setCourseId(quiz.quiz().courseId());
        attempt.setStudentId(studentId);
        attempt.setStudentName(studentName);
        attempt.setSubmittedAt(when);

        int correctCount = 0;
        for (QuizClient.Question q : quiz.questions()) {
            int choice = chosen.getOrDefault(q.id(), -1);
            boolean ok = choice == q.correctIndex();
            if (ok) correctCount++;

            AttemptAnswer a = new AttemptAnswer();
            a.setQuestionId(q.id());
            a.setPosition(q.position());
            a.setQuestionText(q.text());
            a.setOptions(new java.util.ArrayList<>(q.options()));
            a.setChosenIndex(choice);
            a.setCorrectIndex(q.correctIndex());
            a.setCorrect(ok);
            a.setExplanation(q.explanation());
            attempt.addAnswer(a);
        }
        int total = quiz.questions().size();
        attempt.setCorrectCount(correctCount);
        attempt.setTotal(total);
        attempt.setScore(total == 0 ? 0 : Math.round(correctCount * 20.0 / total * 100) / 100.0);
        return attempt;
    }

    @Transactional(readOnly = true)
    public List<AttemptSummary> mine(Long studentId) {
        return attempts.findByStudentIdOrderBySubmittedAtDesc(studentId).stream().map(AttemptSummary::of).toList();
    }

    @Transactional(readOnly = true)
    public AttemptResult get(Long attemptId, Long userId, boolean teacher) {
        Attempt a = attempts.findById(attemptId).orElseThrow(() -> ApiException.notFound("Tentative introuvable"));
        if (!teacher && !a.getStudentId().equals(userId)) {
            throw ApiException.forbidden("Cette tentative ne vous appartient pas");
        }
        return toResult(a);
    }

    private AttemptResult toResult(Attempt a) {
        return new AttemptResult(AttemptSummary.of(a), a.getAnswers().stream().map(AnswerResult::of).toList());
    }
}
