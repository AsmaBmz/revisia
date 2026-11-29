package com.revisia.course.dto;

import com.revisia.course.model.Course;

import java.time.LocalDateTime;

/** Représentation JSON d'un cours (sans le texte complet). */
public record CourseDto(Long id, String title, String description, Long teacherId, String teacherName,
                        String originalFileName, int pageCount, int textLength,
                        String coverUrl, String pdfUrl, LocalDateTime createdAt) {

    public static CourseDto of(Course c) {
        return new CourseDto(c.getId(), c.getTitle(), c.getDescription(), c.getTeacherId(), c.getTeacherName(),
                c.getOriginalFileName(), c.getPageCount(),
                c.getTextContent() == null ? 0 : c.getTextContent().length(),
                "/api/courses/" + c.getId() + "/cover",
                "/api/courses/" + c.getId() + "/pdf",
                c.getCreatedAt());
    }
}
