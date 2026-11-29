package com.revisia.ai.quiz;

import java.util.List;

/** Question telle que produite par le modèle (avant conversion en message gRPC). */
public record QuizDraft(String text, List<String> options, int correctIndex, String explanation) {
}
