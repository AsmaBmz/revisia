package com.revisia.quiz.repository;

import com.revisia.quiz.model.Quiz;
import com.revisia.quiz.model.QuizStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface QuizRepository extends JpaRepository<Quiz, Long> {

    List<Quiz> findByTeacherIdOrderByCreatedAtDesc(Long teacherId);

    List<Quiz> findByStatusOrderByPublishedAtDesc(QuizStatus status);

    List<Quiz> findByTeacherIdAndReadyNotifiedFalse(Long teacherId);
}
