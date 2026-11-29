package com.revisia.quiz.web;

import com.revisia.common.Roles;
import com.revisia.quiz.dto.QuizDtos.*;
import com.revisia.quiz.service.QuizService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/** API REST des quiz (exposée via le gateway sous /api/quizzes). */
@RestController
@RequestMapping("/api/quizzes")
public class QuizController {

    private final QuizService service;

    public QuizController(QuizService service) {
        this.service = service;
    }

    /** Demande de génération : répond 202 Accepted immédiatement, l'IA travaille en arrière-plan. */
    @PostMapping("/generate")
    public ResponseEntity<QuizSummary> generate(@Valid @RequestBody GenerateQuizRequest req,
                                                @RequestHeader(Roles.H_USER_ID) Long userId,
                                                @RequestHeader(Roles.H_USER_ROLE) String role,
                                                @RequestHeader(value = Roles.H_USER_NAME, defaultValue = "") String name) {
        Roles.requireTeacher(role);
        QuizSummary created = service.requestGeneration(req, userId, URLDecoder.decode(name, StandardCharsets.UTF_8));
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(created);
    }

    @GetMapping("/mine")
    public List<QuizSummary> mine(@RequestHeader(Roles.H_USER_ID) Long userId,
                                  @RequestHeader(Roles.H_USER_ROLE) String role) {
        Roles.requireTeacher(role);
        return service.teacherQuizzes(userId);
    }

    @GetMapping("/notifications")
    public List<QuizSummary> notifications(@RequestHeader(Roles.H_USER_ID) Long userId,
                                           @RequestHeader(Roles.H_USER_ROLE) String role) {
        Roles.requireTeacher(role);
        return service.pendingNotifications(userId);
    }

    /** Liste des quiz publiés (visible par tous les utilisateurs connectés). */
    @GetMapping("/published")
    public List<QuizSummary> published() {
        return service.publishedQuizzes();
    }

    @GetMapping("/{id}")
    public QuizDetail detail(@PathVariable Long id,
                             @RequestHeader(Roles.H_USER_ID) Long userId,
                             @RequestHeader(Roles.H_USER_ROLE) String role) {
        return service.detail(id, userId, Roles.TEACHER.equals(role));
    }

    @PutMapping("/{id}/title")
    public QuizSummary rename(@PathVariable Long id, @RequestBody Map<String, String> body,
                              @RequestHeader(Roles.H_USER_ID) Long userId,
                              @RequestHeader(Roles.H_USER_ROLE) String role) {
        Roles.requireTeacher(role);
        return service.rename(id, body.get("title"), userId);
    }

    @PostMapping("/{id}/questions")
    @ResponseStatus(HttpStatus.CREATED)
    public QuestionDto addQuestion(@PathVariable Long id, @Valid @RequestBody QuestionRequest req,
                                   @RequestHeader(Roles.H_USER_ID) Long userId,
                                   @RequestHeader(Roles.H_USER_ROLE) String role) {
        Roles.requireTeacher(role);
        return service.addQuestion(id, req, userId);
    }

    @PutMapping("/{id}/questions/{questionId}")
    public QuestionDto updateQuestion(@PathVariable Long id, @PathVariable Long questionId,
                                      @Valid @RequestBody QuestionRequest req,
                                      @RequestHeader(Roles.H_USER_ID) Long userId,
                                      @RequestHeader(Roles.H_USER_ROLE) String role) {
        Roles.requireTeacher(role);
        return service.updateQuestion(id, questionId, req, userId);
    }

    @DeleteMapping("/{id}/questions/{questionId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteQuestion(@PathVariable Long id, @PathVariable Long questionId,
                               @RequestHeader(Roles.H_USER_ID) Long userId,
                               @RequestHeader(Roles.H_USER_ROLE) String role) {
        Roles.requireTeacher(role);
        service.deleteQuestion(id, questionId, userId);
    }

    @PostMapping("/{id}/publish")
    public QuizSummary publish(@PathVariable Long id,
                               @RequestHeader(Roles.H_USER_ID) Long userId,
                               @RequestHeader(Roles.H_USER_ROLE) String role) {
        Roles.requireTeacher(role);
        return service.publish(id, userId);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id,
                       @RequestHeader(Roles.H_USER_ID) Long userId,
                       @RequestHeader(Roles.H_USER_ROLE) String role) {
        Roles.requireTeacher(role);
        service.delete(id, userId);
    }
}
