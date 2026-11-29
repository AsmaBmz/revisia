package com.revisia.attempt.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Une tentative d'un étudiant sur un quiz publié. */
@Entity
@Getter
@Setter
@NoArgsConstructor
public class Attempt {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long quizId;
    private String quizTitle;
    private Long courseId;

    private Long studentId;
    private String studentName;

    private int correctCount;
    private int total;

    /** Note sur 20. */
    private double score;

    private LocalDateTime submittedAt = LocalDateTime.now();

    @OneToMany(mappedBy = "attempt", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position ASC")
    private List<AttemptAnswer> answers = new ArrayList<>();

    public void addAnswer(AttemptAnswer a) {
        a.setAttempt(this);
        answers.add(a);
    }
}
