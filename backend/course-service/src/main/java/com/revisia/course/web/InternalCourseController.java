package com.revisia.course.web;

import com.revisia.course.model.Course;
import com.revisia.course.service.CourseService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * API interne (non routée par le gateway) : appelée par quiz-service via Eureka
 * pour récupérer le texte d'un cours avant la génération du quiz.
 */
@RestController
@RequestMapping("/internal/courses")
public class InternalCourseController {

    public record CourseContent(Long id, String title, Long teacherId, String text) {
    }

    private final CourseService service;

    public InternalCourseController(CourseService service) {
        this.service = service;
    }

    @GetMapping("/{id}")
    public CourseContent content(@PathVariable Long id) {
        Course c = service.get(id);
        return new CourseContent(c.getId(), c.getTitle(), c.getTeacherId(), c.getTextContent());
    }
}
