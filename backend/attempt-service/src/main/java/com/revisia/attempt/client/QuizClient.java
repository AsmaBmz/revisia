package com.revisia.attempt.client;

import com.revisia.common.ApiException;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.List;

/** Appels REST internes vers quiz-service et auth-service (résolus via Eureka). */
@Component
public class QuizClient {

    public record QuizSummary(Long id, String title, Long courseId, Long teacherId, String status) {
    }

    public record Question(Long id, int position, String text, List<String> options, Integer correctIndex,
                           String explanation) {
    }

    public record QuizDetail(QuizSummary quiz, List<Question> questions) {
    }

    public record Student(Long id, String firstName, String lastName) {
    }

    private final RestClient.Builder builder;

    public QuizClient(RestClient.Builder builder) {
        this.builder = builder;
    }

    public QuizDetail quiz(Long quizId) {
        try {
            return builder.build().get().uri("http://quiz-service/internal/quizzes/{id}", quizId)
                    .retrieve().body(QuizDetail.class);
        } catch (HttpClientErrorException.NotFound e) {
            throw ApiException.notFound("Quiz introuvable");
        }
    }

    public List<QuizDetail> publishedQuizzes() {
        return builder.build().get().uri("http://quiz-service/internal/quizzes/published")
                .retrieve().body(new ParameterizedTypeReference<>() {
                });
    }

    public List<Student> students() {
        return builder.build().get().uri("http://auth-service/internal/users/students")
                .retrieve().body(new ParameterizedTypeReference<>() {
                });
    }
}
