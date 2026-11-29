package com.revisia.quiz.web;

import com.revisia.quiz.dto.QuizDtos.QuizDetail;
import com.revisia.quiz.service.QuizService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * API interne (non exposée par le gateway) : renvoie les quiz AVEC les bonnes réponses.
 * Utilisée par attempt-service pour corriger les tentatives côté serveur.
 */
@RestController
@RequestMapping("/internal/quizzes")
public class InternalQuizController {

    private final QuizService service;

    public InternalQuizController(QuizService service) {
        this.service = service;
    }

    @GetMapping("/{id}")
    public QuizDetail detail(@PathVariable Long id) {
        return service.internalDetail(id);
    }

    @GetMapping("/published")
    public List<QuizDetail> published() {
        return service.internalPublished();
    }
}
