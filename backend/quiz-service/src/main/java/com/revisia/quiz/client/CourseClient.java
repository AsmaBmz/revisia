package com.revisia.quiz.client;

import com.revisia.common.ApiException;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

/** Appel REST interne vers course-service (résolu par Eureka grâce à @LoadBalanced). */
@Component
public class CourseClient {

    public record CourseContent(Long id, String title, Long teacherId, String text) {
    }

    private final RestClient rest;

    public CourseClient(RestClient.Builder builder) {
        this.rest = builder.baseUrl("http://course-service").build();
    }

    public CourseContent get(Long courseId) {
        try {
            return rest.get().uri("/internal/courses/{id}", courseId).retrieve().body(CourseContent.class);
        } catch (HttpClientErrorException.NotFound e) {
            throw ApiException.notFound("Cours introuvable");
        }
    }
}
