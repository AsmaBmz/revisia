package com.revisia.ai.grpc;

import com.revisia.ai.quiz.QuizDraft;
import com.revisia.ai.quiz.QuizGenerator;
import com.revisia.grpc.ai.GenerateQuizRequest;
import com.revisia.grpc.ai.GenerateQuizResponse;
import com.revisia.grpc.ai.GeneratedQuestion;
import com.revisia.grpc.ai.QuizGeneratorGrpc;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Implémentation du service gRPC défini dans quiz_generator.proto. */
@Component
public class QuizGeneratorGrpcService extends QuizGeneratorGrpc.QuizGeneratorImplBase {

    private static final Logger log = LoggerFactory.getLogger(QuizGeneratorGrpcService.class);
    private final QuizGenerator generator;

    public QuizGeneratorGrpcService(QuizGenerator generator) {
        this.generator = generator;
    }

    @Override
    public void generateQuiz(GenerateQuizRequest request, StreamObserver<GenerateQuizResponse> responseObserver) {
        log.info("gRPC GenerateQuiz : '{}' ({} questions, {})", request.getCourseTitle(),
                request.getQuestionCount(), request.getDifficulty());
        try {
            QuizGenerator.Result result = generator.generate(request.getCourseTitle(), request.getCourseText(),
                    request.getDifficulty(), request.getQuestionCount());

            GenerateQuizResponse.Builder response = GenerateQuizResponse.newBuilder().setModel(result.model());
            for (QuizDraft q : result.questions()) {
                response.addQuestions(GeneratedQuestion.newBuilder()
                        .setText(q.text())
                        .addAllOptions(q.options())
                        .setCorrectIndex(q.correctIndex())
                        .setExplanation(q.explanation() == null ? "" : q.explanation())
                        .build());
            }
            responseObserver.onNext(response.build());
            responseObserver.onCompleted();
        } catch (Exception e) {
            log.warn("Échec de génération : {}", e.getMessage());
            responseObserver.onError(Status.INTERNAL.withDescription(e.getMessage()).asRuntimeException());
        }
    }
}
