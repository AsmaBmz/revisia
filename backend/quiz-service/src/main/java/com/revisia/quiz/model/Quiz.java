package com.revisia.quiz.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Getter
@Setter
@NoArgsConstructor
public class Quiz {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String title;

    private Long courseId;
    private String courseTitle;

    private Long teacherId;
    private String teacherName;

    @Enumerated(EnumType.STRING)
    private Difficulty difficulty;

    /** Nombre de questions demandé à l'IA (5 à 20). */
    private int requestedCount;

    @Enumerated(EnumType.STRING)
    private QuizStatus status;

    /** Modèle d'IA utilisé pour générer le brouillon. */
    private String aiModel;

    @Column(length = 1000)
    private String errorMessage;

    /** false tant que l'enseignant n'a pas été notifié que le brouillon est prêt. */
    private boolean readyNotified = true;

    private LocalDateTime createdAt = LocalDateTime.now();
    private LocalDateTime publishedAt;

    @OneToMany(mappedBy = "quiz", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position ASC")
    private List<Question> questions = new ArrayList<>();

    public void addQuestion(Question q) {
        q.setQuiz(this);
        q.setPosition(questions.size() + 1);
        questions.add(q);
    }
}
