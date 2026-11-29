package com.revisia.attempt.seed;

import com.revisia.attempt.client.QuizClient;
import com.revisia.attempt.model.Attempt;
import com.revisia.attempt.repository.AttemptRepository;
import com.revisia.attempt.service.AttemptService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.*;

/**
 * Génère des tentatives aléatoires pour les 40 étudiants sur les quiz publiés.
 * Les données viennent des autres services (auth-service, quiz-service) : on réessaie
 * en arrière-plan toutes les 10 s tant qu'ils ne sont pas encore démarrés.
 */
@Component
public class AttemptSeeder {

    private static final Logger log = LoggerFactory.getLogger(AttemptSeeder.class);

    private final AttemptRepository attempts;
    private final AttemptService attemptService;
    private final QuizClient client;

    public AttemptSeeder(AttemptRepository attempts, AttemptService attemptService, QuizClient client) {
        this.attempts = attempts;
        this.attemptService = attemptService;
        this.client = client;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void seedInBackground() {
        if (attempts.count() > 0) {
            return;
        }
        Thread t = new Thread(() -> {
            for (int i = 0; i < 30; i++) {
                try {
                    seed();
                    return;
                } catch (Exception e) {
                    log.info("Seed attempt-service : services pas encore prêts ({}), nouvel essai dans 10 s", e.getMessage());
                    try {
                        Thread.sleep(10_000);
                    } catch (InterruptedException ex) {
                        return;
                    }
                }
            }
        }, "attempt-seeder");
        t.setDaemon(true);
        t.start();
    }

    private void seed() {
        List<QuizClient.Student> students = client.students();
        List<QuizClient.QuizDetail> quizzes = client.publishedQuizzes();
        if (students.isEmpty() || quizzes.isEmpty()) {
            throw new IllegalStateException("aucun étudiant ou quiz");
        }
        Random random = new Random(7);
        List<Attempt> generated = new ArrayList<>();
        for (QuizClient.Student s : students) {
            if (s.id() == 4L) continue; // l'étudiant de démo commence sans historique
            double level = 0.35 + random.nextDouble() * 0.6; // "niveau" de l'étudiant
            for (QuizClient.QuizDetail quiz : quizzes) {
                if (random.nextDouble() < 0.3) continue; // tous les étudiants ne font pas tous les quiz
                Map<Long, Integer> chosen = new HashMap<>();
                for (QuizClient.Question q : quiz.questions()) {
                    // Certaines questions sont plus difficiles que d'autres (selon leur position)
                    double p = level - (q.position() % 3) * 0.12;
                    int answer = random.nextDouble() < p ? q.correctIndex()
                            : (q.correctIndex() + 1 + random.nextInt(q.options().size() - 1)) % q.options().size();
                    chosen.put(q.id(), answer);
                }
                LocalDateTime when = LocalDateTime.now().minusDays(random.nextInt(10)).minusHours(random.nextInt(24));
                generated.add(attemptService.grade(quiz, chosen, s.id(), s.firstName() + " " + s.lastName(), when));
            }
        }
        attempts.saveAll(generated);
        log.info("Seed attempt-service : {} tentatives générées pour {} étudiants", generated.size(), students.size() - 1);
    }
}
