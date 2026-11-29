package com.revisia.ai.explain;

import com.revisia.ai.gemini.GeminiClient;
import com.revisia.common.ApiException;
import com.revisia.common.Roles;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Explication d'une question ratée, renvoyée en streaming (Server-Sent Events) :
 * le texte s'affiche côté Angular au fil de l'eau, mot après mot.
 */
@RestController
@RequestMapping("/api/ai")
public class ExplainController {

    private static final Logger log = LoggerFactory.getLogger(ExplainController.class);

    public record ExplainRequest(Long attemptId, Long questionId) {
    }

    /** Vue partielle de la réponse d'attempt-service. */
    record AnswerResult(Long questionId, String questionText, List<String> options, int chosenIndex,
                        int correctIndex, boolean correct, String explanation) {
    }

    record AttemptSummary(String quizTitle) {
    }

    record AttemptResult(AttemptSummary attempt, List<AnswerResult> answers) {
    }

    private final GeminiClient gemini;
    private final RestClient.Builder restBuilder;
    private final ExecutorService executor = Executors.newCachedThreadPool();

    public ExplainController(GeminiClient gemini, RestClient.Builder restBuilder) {
        this.gemini = gemini;
        this.restBuilder = restBuilder;
    }

    @PostMapping(value = "/explain", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter explain(@RequestBody ExplainRequest req,
                              @RequestHeader(Roles.H_USER_ID) String userId,
                              @RequestHeader(Roles.H_USER_ROLE) String role) {
        // 1. On récupère la tentative auprès d'attempt-service (qui vérifie qu'elle appartient à l'étudiant)
        AnswerResult answer;
        String quizTitle;
        try {
            AttemptResult attempt = restBuilder.build().get()
                    .uri("http://attempt-service/api/attempts/{id}", req.attemptId())
                    .header(Roles.H_USER_ID, userId)
                    .header(Roles.H_USER_ROLE, role)
                    .retrieve().body(AttemptResult.class);
            quizTitle = attempt.attempt().quizTitle();
            answer = attempt.answers().stream().filter(a -> a.questionId().equals(req.questionId())).findFirst()
                    .orElseThrow(() -> ApiException.notFound("Question introuvable dans cette tentative"));
        } catch (HttpClientErrorException e) {
            throw ApiException.notFound("Tentative introuvable");
        }

        // 2. On répond tout de suite avec un flux SSE, rempli depuis un autre thread
        SseEmitter emitter = new SseEmitter(180_000L);
        AnswerResult a = answer;
        executor.submit(() -> {
            try {
                if (gemini.isConfigured()) {
                    gemini.stream(prompt(quizTitle, a), chunk -> sendWords(emitter, chunk, 15));
                } else {
                    sendWords(emitter, demoExplanation(a), 45);
                }
                emitter.send(SseEmitter.event().name("done").data(Map.of("t", "")));
                emitter.complete();
            } catch (Exception e) {
                log.warn("Explication interrompue : {}", e.getMessage());
                try {
                    emitter.send(SseEmitter.event().name("error").data(Map.of("t", "Le service d'IA est momentanément indisponible.")));
                } catch (IOException ignored) {
                }
                emitter.complete();
            }
        });
        return emitter;
    }

    /** Découpe un morceau de texte en mots et les envoie un par un (effet "machine à écrire"). */
    private void sendWords(SseEmitter emitter, String text, long delayMs) {
        try {
            for (String word : text.split("(?<=\\s)")) {
                emitter.send(SseEmitter.event().data(Map.of("t", word), MediaType.APPLICATION_JSON));
                Thread.sleep(delayMs);
            }
        } catch (IOException | InterruptedException e) {
            throw new IllegalStateException("Client déconnecté", e);
        }
    }

    private String prompt(String quizTitle, AnswerResult a) {
        String chosen = a.chosenIndex() >= 0 ? a.options().get(a.chosenIndex()) : "(aucune réponse)";
        StringBuilder opts = new StringBuilder();
        for (int i = 0; i < a.options().size(); i++) {
            opts.append("- ").append(a.options().get(i)).append('\n');
        }
        return """
                Tu es un tuteur bienveillant. Un étudiant s'est trompé à une question du quiz "%s".
                Question : %s
                Propositions :
                %s
                Réponse de l'étudiant : %s
                Bonne réponse : %s
                Indication de l'enseignant : %s

                Explique en français, en 4 à 7 phrases simples et sans titre ni liste :
                pourquoi la réponse de l'étudiant est incorrecte, pourquoi la bonne réponse est correcte,
                puis donne une astuce pour retenir la notion. Tutoie l'étudiant.
                """.formatted(quizTitle, a.questionText(), opts, chosen, a.options().get(a.correctIndex()),
                a.explanation() == null ? "aucune" : a.explanation());
    }

    private String demoExplanation(AnswerResult a) {
        String good = a.options().get(a.correctIndex());
        String start = a.chosenIndex() >= 0
                ? "Tu as choisi « " + a.options().get(a.chosenIndex()) + " », mais ce n'est pas la bonne réponse. "
                : "Tu n'as pas répondu à cette question. ";
        return start + "La bonne réponse est « " + good + " ». "
                + (a.explanation() == null || a.explanation().isBlank() ? "" : a.explanation() + " ")
                + "Astuce : relis le passage du cours qui traite de cette notion et essaie de reformuler la définition avec tes propres mots. "
                + "(Explication générée en mode démo : ajoute une clé Gemini pour obtenir une explication personnalisée.)";
    }
}
