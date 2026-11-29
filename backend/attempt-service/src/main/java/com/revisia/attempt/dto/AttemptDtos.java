package com.revisia.attempt.dto;

import com.revisia.attempt.model.Attempt;
import com.revisia.attempt.model.AttemptAnswer;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;
import java.util.List;

public final class AttemptDtos {

    private AttemptDtos() {
    }

    public record AnswerRequest(@NotNull Long questionId, Integer chosenIndex) {
    }

    public record SubmitAttemptRequest(@NotNull Long quizId, @NotEmpty List<AnswerRequest> answers) {
    }

    public record AnswerResult(Long questionId, int position, String questionText, List<String> options,
                               int chosenIndex, int correctIndex, boolean correct, String explanation) {
        public static AnswerResult of(AttemptAnswer a) {
            return new AnswerResult(a.getQuestionId(), a.getPosition(), a.getQuestionText(), List.copyOf(a.getOptions()),
                    a.getChosenIndex(), a.getCorrectIndex(), a.isCorrect(), a.getExplanation());
        }
    }

    public record AttemptSummary(Long id, Long quizId, String quizTitle, Long courseId, double score,
                                 int correctCount, int total, LocalDateTime submittedAt) {
        public static AttemptSummary of(Attempt a) {
            return new AttemptSummary(a.getId(), a.getQuizId(), a.getQuizTitle(), a.getCourseId(), a.getScore(),
                    a.getCorrectCount(), a.getTotal(), a.getSubmittedAt());
        }
    }

    public record AttemptResult(AttemptSummary attempt, List<AnswerResult> answers) {
    }
}
