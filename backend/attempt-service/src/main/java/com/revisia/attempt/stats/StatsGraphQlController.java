package com.revisia.attempt.stats;

import com.revisia.attempt.stats.StatsService.AttemptInfo;
import com.revisia.attempt.stats.StatsService.MissedQuestion;
import com.revisia.attempt.stats.StatsService.QuizStats;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

import java.util.List;

/**
 * Contrôleur GraphQL (schéma : resources/graphql/schema.graphqls).
 * L'accès est réservé aux enseignants par le gateway.
 */
@Controller
public class StatsGraphQlController {

    private final StatsService stats;

    public StatsGraphQlController(StatsService stats) {
        this.stats = stats;
    }

    @QueryMapping
    public QuizStats quizStats(@Argument Long quizId) {
        return stats.forQuiz(quizId);
    }

    @QueryMapping
    public List<QuizStats> quizzesStats(@Argument List<Long> quizIds) {
        return quizIds.stream().map(stats::forQuiz).toList();
    }

    @SchemaMapping(typeName = "QuizStats", field = "mostMissed")
    public List<MissedQuestion> mostMissed(QuizStats s, @Argument int limit) {
        return s.allMissed().stream().limit(limit).toList();
    }

    @SchemaMapping(typeName = "QuizStats", field = "recentAttempts")
    public List<AttemptInfo> recentAttempts(QuizStats s, @Argument int limit) {
        return s.allRecent().stream().limit(limit).toList();
    }
}
