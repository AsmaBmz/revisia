package com.revisia.quiz.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/** Question à choix multiple (une seule bonne réponse). */
@Entity
@Getter
@Setter
@NoArgsConstructor
public class Question {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    private Quiz quiz;

    private int position;

    @Column(length = 1000)
    private String text;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "question_option")
    @OrderColumn(name = "option_index")
    @Column(name = "option_text", length = 500)
    private List<String> options = new ArrayList<>();

    private int correctIndex;

    @Column(length = 2000)
    private String explanation;

    /** true si l'enseignant a modifié ou ajouté cette question (traçabilité IA / humain). */
    private boolean editedByTeacher;

    public Question(String text, List<String> options, int correctIndex, String explanation) {
        this.text = text;
        this.options = new ArrayList<>(options);
        this.correctIndex = correctIndex;
        this.explanation = explanation;
    }
}
