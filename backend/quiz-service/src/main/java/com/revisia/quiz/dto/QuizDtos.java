package com.revisia.quiz.dto;

import com.revisia.quiz.model.Difficulty;
import com.revisia.quiz.model.Question;
import com.revisia.quiz.model.Quiz;
import com.revisia.quiz.model.QuizStatus;
import jakarta.validation.constraints.*;

import java.time.LocalDateTime;
import java.util.List;

public final class QuizDtos {

    private QuizDtos() {
    }

    /** Demande de génération envoyée par l'enseignant. */
    public record GenerateQuizRequest(
            @NotNull Long courseId,
            String title,
            @NotNull Difficulty difficulty,
            @Min(value = 5, message = "5 questions minimum") @Max(value = 20, message = "20 questions maximum") int questionCount) {
    }

    /** Création / modification d'une question par l'enseignant. */
    public record QuestionRequest(
            @NotBlank String text,
            @NotNull @Size(min = 2, max = 6, message = "2 à 6 propositions") List<@NotBlank String> options,
            @Min(0) int correctIndex,
            String explanation) {
    }

    public record QuizSummary(Long id, String title, Long courseId, String courseTitle, Long teacherId, String teacherName,
                              Difficulty difficulty, int requestedCount, int questionCount, QuizStatus status,
                              String aiModel, String errorMessage, String coverUrl,
                              LocalDateTime createdAt, LocalDateTime publishedAt) {
        public static QuizSummary of(Quiz q) {
            return new QuizSummary(q.getId(), q.getTitle(), q.getCourseId(), q.getCourseTitle(), q.getTeacherId(), q.getTeacherName(),
                    q.getDifficulty(), q.getRequestedCount(), q.getQuestions().size(), q.getStatus(),
                    q.getAiModel(), q.getErrorMessage(), "/api/courses/" + q.getCourseId() + "/cover",
                    q.getCreatedAt(), q.getPublishedAt());
        }
    }

    /**
     * Question renvoyée au client. Pour un étudiant qui passe le quiz,
     * correctIndex et explanation sont null : la correction se fait côté serveur.
     */
    public record QuestionDto(Long id, int position, String text, List<String> options,
                              Integer correctIndex, String explanation, boolean editedByTeacher) {
        public static QuestionDto full(Question q) {
            return new QuestionDto(q.getId(), q.getPosition(), q.getText(), List.copyOf(q.getOptions()),
                    q.getCorrectIndex(), q.getExplanation(), q.isEditedByTeacher());
        }

        public static QuestionDto hidden(Question q) {
            return new QuestionDto(q.getId(), q.getPosition(), q.getText(), List.copyOf(q.getOptions()),
                    null, null, false);
        }
    }

    public record QuizDetail(QuizSummary quiz, List<QuestionDto> questions) {
    }
}
