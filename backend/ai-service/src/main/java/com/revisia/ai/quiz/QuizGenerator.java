package com.revisia.ai.quiz;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.revisia.ai.gemini.GeminiClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.*;

/** Construit le prompt, appelle Gemini, puis valide et nettoie le JSON renvoyé. */
@Service
public class QuizGenerator {

    private static final Logger log = LoggerFactory.getLogger(QuizGenerator.class);
    private static final int MAX_COURSE_CHARS = 60_000;

    private final GeminiClient gemini;
    private final DemoQuizGenerator demo;
    private final ObjectMapper mapper = new ObjectMapper();
    private final Random random = new Random();

    public QuizGenerator(GeminiClient gemini, DemoQuizGenerator demo) {
        this.gemini = gemini;
        this.demo = demo;
    }

    public record Result(List<QuizDraft> questions, String model) {
    }

    public Result generate(String title, String courseText, String difficulty, int count) throws Exception {
        if (!gemini.isConfigured()) {
            return new Result(demo.generate(courseText, count), "demo (sans clé Gemini)");
        }
        String text = courseText.length() > MAX_COURSE_CHARS ? courseText.substring(0, MAX_COURSE_CHARS) : courseText;
        String raw = gemini.generate(prompt(title, text, difficulty, count), true);
        List<QuizDraft> questions = parse(raw);
        if (questions.isEmpty()) {
            throw new IllegalStateException("Le modèle n'a renvoyé aucune question exploitable");
        }
        log.info("Gemini a généré {} questions (demandé : {})", questions.size(), count);
        return new Result(questions.stream().limit(count).toList(), gemini.model());
    }

    private String prompt(String title, String text, String difficulty, int count) {
        String level = switch (difficulty) {
            case "FACILE" -> "facile : définitions et notions de base, formulées simplement";
            case "DIFFICILE" -> "difficile : questions de compréhension, d'application et de comparaison, avec des distracteurs plausibles";
            default -> "moyen : compréhension des concepts principaux";
        };
        return """
                Tu es un enseignant universitaire. À partir du cours ci-dessous, rédige un quiz en français.

                Contraintes :
                - exactement %d questions à choix multiple ;
                - niveau de difficulté %s ;
                - chaque question a exactement 4 propositions, dont UNE SEULE est correcte ;
                - les questions portent uniquement sur le contenu du cours ;
                - l'explication (1 à 3 phrases) justifie la bonne réponse en s'appuyant sur le cours.

                Réponds uniquement avec un JSON de la forme :
                {"questions":[{"text":"...","options":["...","...","...","..."],"correctIndex":0,"explanation":"..."}]}

                Titre du cours : %s

                Cours :
                \"\"\"
                %s
                \"\"\"
                """.formatted(count, level, title, text);
    }

    /** Validation défensive : on ne garde que les questions bien formées, puis on mélange les propositions. */
    List<QuizDraft> parse(String raw) throws Exception {
        String json = raw.trim();
        if (json.startsWith("```")) {
            json = json.replaceAll("^```(json)?", "").replaceAll("```$", "").trim();
        }
        JsonNode root = mapper.readTree(json);
        JsonNode array = root.isArray() ? root : root.path("questions");
        List<QuizDraft> result = new ArrayList<>();
        for (JsonNode q : array) {
            String text = q.path("text").asText("").trim();
            List<String> options = new ArrayList<>();
            q.path("options").forEach(o -> options.add(o.asText("").trim()));
            int correct = q.path("correctIndex").asInt(-1);
            if (text.isEmpty() || options.size() < 2 || correct < 0 || correct >= options.size()
                    || options.stream().anyMatch(String::isEmpty)) {
                continue;
            }
            result.add(shuffle(new QuizDraft(text, options, correct, q.path("explanation").asText("").trim())));
        }
        return result;
    }

    /** Les modèles placent souvent la bonne réponse en premier : on mélange les propositions. */
    private QuizDraft shuffle(QuizDraft q) {
        String good = q.options().get(q.correctIndex());
        List<String> options = new ArrayList<>(q.options());
        Collections.shuffle(options, random);
        return new QuizDraft(q.text(), options, options.indexOf(good), q.explanation());
    }
}
