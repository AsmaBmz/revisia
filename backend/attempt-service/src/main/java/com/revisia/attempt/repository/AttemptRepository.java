package com.revisia.attempt.repository;

import com.revisia.attempt.model.Attempt;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AttemptRepository extends JpaRepository<Attempt, Long> {

    List<Attempt> findByStudentIdOrderBySubmittedAtDesc(Long studentId);

    List<Attempt> findByQuizIdOrderBySubmittedAtDesc(Long quizId);
}
