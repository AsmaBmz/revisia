package com.revisia.attempt;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.web.client.RestClient;

/** Service métier 4 : tentatives des étudiants, correction et statistiques (GraphQL). */
@SpringBootApplication(scanBasePackages = {"com.revisia.attempt", "com.revisia.common"})
public class AttemptServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(AttemptServiceApplication.class, args);
    }

    @Bean
    @LoadBalanced
    public RestClient.Builder restClientBuilder() {
        return RestClient.builder();
    }
}
