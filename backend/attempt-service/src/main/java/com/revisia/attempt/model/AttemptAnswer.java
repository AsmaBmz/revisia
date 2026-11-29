package com.revisia.attempt.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * Réponse à une question. On garde une copie de la question (texte, propositions, explication)
 * pour que le détail de la tentative reste lisible même si le quiz change plus tard.
 */
@Entity
@Getter
@Setter
@NoArgsConstructor
public class AttemptAnswer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    private Attempt attempt;

    private Long questionId;
    private int position;

    @Column(length = 1000)
    private String questionText;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "attempt_answer_option")
    @OrderColumn(name = "option_index")
    @Column(name = "option_text", length = 500)
    private List<String> options = new ArrayList<>();

    /** -1 si l'étudiant n'a pas répondu. */
    private int chosenIndex;
    private int correctIndex;
    private boolean correct;

    @Column(length = 2000)
    private String explanation;
}
