package com.revisia.quiz.service;

import com.revisia.grpc.ai.GenerateQuizRequest;
import com.revisia.grpc.ai.GenerateQuizResponse;
import com.revisia.grpc.ai.GeneratedQuestion;
import com.revisia.grpc.ai.QuizGeneratorGrpc;
import com.revisia.quiz.model.Question;
import com.revisia.quiz.model.Quiz;
import com.revisia.quiz.model.QuizStatus;
import com.revisia.quiz.repository.QuizRepository;
import io.grpc.StatusRuntimeException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.concurrent.TimeUnit;

/**
 * Génération en arrière-plan : la méthode est @Async, donc la requête HTTP de l'enseignant
 * est déjà terminée (réponse 202) quand l'IA commence à travailler.
 */
@Service
public class QuizGenerationService {

    private static final Logger log = LoggerFactory.getLogger(QuizGenerationService.class);

    private final QuizRepository quizzes;
    private final QuizGeneratorGrpc.QuizGeneratorBlockingStub aiStub;
    private final TransactionTemplate tx;

    public QuizGenerationService(QuizRepository quizzes, QuizGeneratorGrpc.QuizGeneratorBlockingStub aiStub,
                                 TransactionTemplate tx) {
        this.quizzes = quizzes;
        this.aiStub = aiStub;
        this.tx = tx;
    }

    @Async
    public void generate(Long quizId, String courseText) {
        Quiz quiz = quizzes.findById(quizId).orElseThrow();
        log.info("Génération du quiz {} ({} questions, {}) ...", quizId, quiz.getRequestedCount(), quiz.getDifficulty());
        try {
            // Appel gRPC vers ai-service
            GenerateQuizResponse response = aiStub
                    .withDeadlineAfter(5, TimeUnit.MINUTES)
                    .generateQuiz(GenerateQuizRequest.newBuilder()
                            .setCourseTitle(quiz.getCourseTitle())
                            .setCourseText(courseText)
                            .setDifficulty(quiz.getDifficulty().name())
                            .setQuestionCount(quiz.getRequestedCount())
                            .build());

            tx.executeWithoutResult(status -> {
                Quiz q = quizzes.findById(quizId).orElseThrow();
                q.getQuestions().clear();
                for (GeneratedQuestion g : response.getQuestionsList()) {
                    q.addQuestion(new Question(g.getText(), g.getOptionsList(), g.getCorrectIndex(), g.getExplanation()));
                }
                q.setAiModel(response.getModel());
                q.setStatus(QuizStatus.DRAFT);
                q.setReadyNotified(false);
                quizzes.save(q);
            });
            log.info("Quiz {} : brouillon prêt ({} questions)", quizId, response.getQuestionsCount());
        } catch (StatusRuntimeException e) {
            fail(quizId, "Service IA indisponible ou en erreur : " + e.getStatus().getDescription());
        } catch (Exception e) {
            fail(quizId, "Erreur pendant la génération : " + e.getMessage());
        }
    }

    private void fail(Long quizId, String message) {
        log.warn("Quiz {} : échec de génération - {}", quizId, message);
        tx.executeWithoutResult(status -> quizzes.findById(quizId).ifPresent(q -> {
            q.setStatus(QuizStatus.FAILED);
            q.setErrorMessage(message);
            q.setReadyNotified(false);
            quizzes.save(q);
        }));
    }
}
