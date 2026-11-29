package com.revisia.gateway;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.CorsWebFilter;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;

import java.util.List;

/**
 * Service technique 3 : point d'entrée unique du backend (http://localhost:8080).
 * Il route chaque préfixe d'URL vers le bon microservice (via Eureka, "lb://")
 * et vérifie le jeton JWT (voir {@link JwtAuthFilter}).
 */
@SpringBootApplication
public class GatewayServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(GatewayServiceApplication.class, args);
    }

    @Bean
    public RouteLocator routes(RouteLocatorBuilder builder) {
        return builder.routes()
                .route("auth-service", r -> r.path("/api/auth/**").uri("lb://auth-service"))
                .route("course-service", r -> r.path("/api/courses/**").uri("lb://course-service"))
                .route("quiz-service", r -> r.path("/api/quizzes/**").uri("lb://quiz-service"))
                .route("attempt-service", r -> r.path("/api/attempts/**", "/api/stats/**").uri("lb://attempt-service"))
                .route("ai-service", r -> r.path("/api/ai/**").uri("lb://ai-service"))
                .build();
    }

    @Bean
    public CorsWebFilter corsWebFilter(@Value("${revisia.cors.allowed-origin:http://localhost:4200}") String origin) {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(List.of(origin));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return new CorsWebFilter(source);
    }
}
