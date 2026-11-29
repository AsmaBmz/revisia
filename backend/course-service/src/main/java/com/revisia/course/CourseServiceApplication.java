package com.revisia.course;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Service métier 2 : dépôt des cours (PDF), extraction du texte et images de couverture. */
@SpringBootApplication(scanBasePackages = {"com.revisia.course", "com.revisia.common"})
public class CourseServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(CourseServiceApplication.class, args);
    }
}
