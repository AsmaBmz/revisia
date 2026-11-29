package com.revisia.attempt.stats;

import com.revisia.attempt.model.Attempt;
import com.revisia.attempt.model.AttemptAnswer;
import com.revisia.attempt.repository.AttemptRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

/** Calcule les statistiques d'un quiz à partir des tentatives enregistrées. */
@Service
public class StatsService {

    public record ScoreBucket(String label, int count) {
    }

    public record MissedQuestion(Long questionId, int position, String questionText, int answers, int misses,
                                 double missRate) {
    }

    public record AttemptInfo(Long id, String studentName, double score, int correctCount, int total,
                              String submittedAt) {
    }

    /** allMissed et allRecent sont complets ; GraphQL applique ensuite l'argument "limit". */
    public record QuizStats(Long quizId, String quizTitle, int attemptsCount, int studentsCount,
                            double averageScore, double bestScore, double worstScore, double successRate,
                            List<ScoreBucket> distribution, List<MissedQuestion> allMissed,
                            List<AttemptInfo> allRecent) {
    }

    private final AttemptRepository attempts;

    public StatsService(AttemptRepository attempts) {
        this.attempts = attempts;
    }

    @Transactional(readOnly = true)
    public QuizStats forQuiz(Long quizId) {
        List<Attempt> list = attempts.findByQuizIdOrderBySubmittedAtDesc(quizId);
        if (list.isEmpty()) {
            return new QuizStats(quizId, null, 0, 0, 0, 0, 0, 0, buckets(list), List.of(), List.of());
        }
        DoubleSummaryStatistics s = list.stream().mapToDouble(Attempt::getScore).summaryStatistics();
        long success = list.stream().filter(a -> a.getScore() >= 10).count();
        int students = (int) list.stream().map(Attempt::getStudentId).distinct().count();

        // Questions les plus ratées
        Map<Long, List<AttemptAnswer>> byQuestion = list.stream()
                .flatMap(a -> a.getAnswers().stream())
                .collect(Collectors.groupingBy(AttemptAnswer::getQuestionId, LinkedHashMap::new, Collectors.toList()));
        List<MissedQuestion> missed = byQuestion.values().stream().map(answers -> {
                    AttemptAnswer first = answers.get(0);
                    int misses = (int) answers.stream().filter(a -> !a.isCorrect()).count();
                    return new MissedQuestion(first.getQuestionId(), first.getPosition(), first.getQuestionText(),
                            answers.size(), misses, round(misses * 100.0 / answers.size()));
                })
                .sorted(Comparator.comparingDouble(MissedQuestion::missRate).reversed())
                .toList();

        List<AttemptInfo> recent = list.stream()
                .map(a -> new AttemptInfo(a.getId(), a.getStudentName(), a.getScore(), a.getCorrectCount(),
                        a.getTotal(), a.getSubmittedAt().toString()))
                .toList();

        return new QuizStats(quizId, list.get(0).getQuizTitle(), list.size(), students,
                round(s.getAverage()), s.getMax(), s.getMin(), round(success * 100.0 / list.size()),
                buckets(list), missed, recent);
    }

    /** Répartition des notes par tranches de 4 points. */
    private List<ScoreBucket> buckets(List<Attempt> list) {
        String[] labels = {"0-4", "4-8", "8-12", "12-16", "16-20"};
        int[] counts = new int[labels.length];
        for (Attempt a : list) {
            counts[Math.min((int) (a.getScore() / 4), labels.length - 1)]++;
        }
        List<ScoreBucket> result = new ArrayList<>();
        for (int i = 0; i < labels.length; i++) result.add(new ScoreBucket(labels[i], counts[i]));
        return result;
    }

    private static double round(double v) {
        return Math.round(v * 100) / 100.0;
    }
}
