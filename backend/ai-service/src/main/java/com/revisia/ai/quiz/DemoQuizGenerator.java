package com.revisia.ai.quiz;

import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Générateur de secours utilisé quand aucune clé Gemini n'est configurée :
 * il fabrique des questions "texte à trous" à partir des phrases du cours.
 * Il permet de faire tourner toute l'application hors ligne (démo, tests).
 */
@Component
public class DemoQuizGenerator {

    private static final Set<String> STOP = Set.of("lorsque", "permet", "contient", "entre", "toutes", "chaque",
            "autres", "plusieurs", "exemple", "notamment", "également", "toujours", "seulement", "pendant");

    public List<QuizDraft> generate(String text, int count) {
        Random random = new Random(text.hashCode());
        List<String> sentences = Arrays.stream(text.replace("\n", " ").split("(?<=[.!?])\\s+"))
                .map(String::trim)
                .filter(s -> s.length() > 50 && s.length() < 260)
                .collect(Collectors.toCollection(ArrayList::new));
        List<String> vocabulary = words(text).stream().distinct().collect(Collectors.toCollection(ArrayList::new));

        List<QuizDraft> result = new ArrayList<>();
        Collections.shuffle(sentences, random);
        for (String sentence : sentences) {
            if (result.size() >= count) break;
            List<String> candidates = words(sentence);
            if (candidates.isEmpty()) continue;
            String answer = candidates.stream().max(Comparator.comparingInt(String::length)).orElseThrow();

            List<String> distractors = vocabulary.stream()
                    .filter(w -> !w.equalsIgnoreCase(answer))
                    .collect(Collectors.toCollection(ArrayList::new));
            Collections.shuffle(distractors, random);
            if (distractors.size() < 3) continue;

            List<String> options = new ArrayList<>(List.of(answer, distractors.get(0), distractors.get(1), distractors.get(2)));
            Collections.shuffle(options, random);
            String blanked = sentence.replaceFirst("\\b" + java.util.regex.Pattern.quote(answer) + "\\b", "_____");
            result.add(new QuizDraft(
                    "Complétez cette phrase du cours : « " + blanked + " »",
                    options,
                    options.indexOf(answer),
                    "D'après le cours : « " + sentence + " »"));
        }
        return result;
    }

    private List<String> words(String s) {
        return Arrays.stream(s.split("[^\\p{L}\\p{N}-]+"))
                .filter(w -> w.length() >= 7 && !STOP.contains(w.toLowerCase()))
                .toList();
    }
}
