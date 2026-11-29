package com.revisia.course.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@NoArgsConstructor
public class Course {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String title;

    @Column(length = 1000)
    private String description;

    private Long teacherId;
    private String teacherName;

    /** Chemins des fichiers sur disque (dossier data/uploads/courses/{id}). */
    private String pdfPath;
    private String coverPath;
    private String originalFileName;

    private int pageCount;

    /** Texte extrait du PDF : c'est lui qui est envoyé à l'IA. */
    @Lob
    @Column(columnDefinition = "CLOB")
    private String textContent;

    private LocalDateTime createdAt = LocalDateTime.now();
}
