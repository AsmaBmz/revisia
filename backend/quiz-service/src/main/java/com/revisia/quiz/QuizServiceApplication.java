package com.revisia.quiz;

import com.revisia.grpc.ai.QuizGeneratorGrpc;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.web.client.RestClient;

/** Service métier 3 : cycle de vie des quiz (génération → brouillon → relecture → publication). */
@SpringBootApplication(scanBasePackages = {"com.revisia.quiz", "com.revisia.common"})
@EnableAsync
public class QuizServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(QuizServiceApplication.class, args);
    }

    /** Client REST "load-balancé" : http://course-service/... est résolu via Eureka. */
    @Bean
    @LoadBalanced
    public RestClient.Builder restClientBuilder() {
        return RestClient.builder();
    }

    /** Canal gRPC vers ai-service (port gRPC 9095). */
    @Bean(destroyMethod = "shutdownNow")
    public ManagedChannel aiChannel(@Value("${revisia.ai-grpc.host:localhost}") String host,
                                    @Value("${revisia.ai-grpc.port:9095}") int port) {
        return ManagedChannelBuilder.forAddress(host, port)
                .usePlaintext()
                .maxInboundMessageSize(16 * 1024 * 1024)
                .build();
    }

    @Bean
    public QuizGeneratorGrpc.QuizGeneratorBlockingStub quizGeneratorStub(ManagedChannel aiChannel) {
        return QuizGeneratorGrpc.newBlockingStub(aiChannel);
    }
}
