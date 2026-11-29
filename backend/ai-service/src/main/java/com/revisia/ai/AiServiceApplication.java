package com.revisia.ai;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.web.client.RestClient;

/**
 * Service métier 5 : intégration du modèle d'IA (Google Gemini).
 * - serveur gRPC (port 9095) : génération des quiz, appelé par quiz-service ;
 * - REST + SSE (/api/ai/explain) : explication d'une question ratée, affichée mot après mot.
 */
@SpringBootApplication(scanBasePackages = {"com.revisia.ai", "com.revisia.common"})
public class AiServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(AiServiceApplication.class, args);
    }

    @Bean
    @LoadBalanced
    public RestClient.Builder restClientBuilder() {
        return RestClient.builder();
    }
}
