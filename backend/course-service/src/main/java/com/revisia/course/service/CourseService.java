package com.revisia.course.service;

import com.revisia.common.ApiException;
import com.revisia.course.model.Course;
import com.revisia.course.repository.CourseRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

@Service
public class CourseService {

    private final CourseRepository courses;
    private final PdfService pdfService;
    private final CoverGenerator coverGenerator;
    private final Path storageDir;

    public CourseService(CourseRepository courses, PdfService pdfService, CoverGenerator coverGenerator,
                         @Value("${revisia.storage-dir:./data/uploads}") String storageDir) {
        this.courses = courses;
        this.pdfService = pdfService;
        this.coverGenerator = coverGenerator;
        this.storageDir = Path.of(storageDir, "courses").toAbsolutePath();
    }

    /** Dépôt d'un cours : enregistre le PDF, extrait son texte, enregistre ou génère la couverture. */
    public Course create(String title, String description, MultipartFile pdf, MultipartFile cover,
                         Long teacherId, String teacherName) {
        if (pdf == null || pdf.isEmpty()) {
            throw ApiException.badRequest("Le fichier PDF du cours est obligatoire");
        }
        if (cover != null && !cover.isEmpty() && (cover.getContentType() == null || !cover.getContentType().startsWith("image/"))) {
            throw ApiException.badRequest("La couverture doit être une image (PNG, JPG...)");
        }
        try {
            byte[] bytes = pdf.getBytes();
            PdfService.Extracted extracted = pdfService.extract(bytes);
            if (extracted.text().length() < 200) {
                throw ApiException.badRequest("Le PDF ne contient pas assez de texte (PDF scanné ?)");
            }

            Course c = new Course();
            c.setTitle(title);
            c.setDescription(description);
            c.setTeacherId(teacherId);
            c.setTeacherName(teacherName);
            c.setOriginalFileName(pdf.getOriginalFilename());
            c.setPageCount(extracted.pages());
            c.setTextContent(extracted.text());
            courses.save(c); // pour obtenir l'id

            Path dir = Files.createDirectories(storageDir.resolve(String.valueOf(c.getId())));
            Path pdfPath = dir.resolve("course.pdf");
            Files.write(pdfPath, bytes);
            c.setPdfPath(pdfPath.toString());

            if (cover != null && !cover.isEmpty()) {
                String ext = cover.getContentType().contains("png") ? ".png" : ".jpg";
                Path coverPath = dir.resolve("cover" + ext);
                cover.transferTo(coverPath);
                c.setCoverPath(coverPath.toString());
            } else {
                Path coverPath = dir.resolve("cover.png");
                coverGenerator.generate(coverPath, title);
                c.setCoverPath(coverPath.toString());
            }
            return courses.save(c);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Variante utilisée par le jeu de données de démonstration. */
    public Course createDemo(String title, String description, String body, Long teacherId, String teacherName) throws IOException {
        Course c = new Course();
        c.setTitle(title);
        c.setDescription(description);
        c.setTeacherId(teacherId);
        c.setTeacherName(teacherName);
        c.setOriginalFileName(title.replaceAll("[^A-Za-z0-9]+", "_") + ".pdf");
        courses.save(c);

        Path dir = Files.createDirectories(storageDir.resolve(String.valueOf(c.getId())));
        Path pdfPath = dir.resolve("course.pdf");
        pdfService.writeSimplePdf(pdfPath, title, body);
        PdfService.Extracted extracted = pdfService.extract(Files.readAllBytes(pdfPath));
        Path coverPath = dir.resolve("cover.png");
        coverGenerator.generate(coverPath, title);

        c.setPdfPath(pdfPath.toString());
        c.setCoverPath(coverPath.toString());
        c.setPageCount(extracted.pages());
        c.setTextContent(extracted.text());
        return courses.save(c);
    }

    public Course get(Long id) {
        return courses.findById(id).orElseThrow(() -> ApiException.notFound("Cours introuvable"));
    }

    public List<Course> byTeacher(Long teacherId) {
        return courses.findByTeacherIdOrderByCreatedAtDesc(teacherId);
    }

    public void delete(Long id, Long teacherId) {
        Course c = get(id);
        if (!c.getTeacherId().equals(teacherId)) {
            throw ApiException.forbidden("Ce cours ne vous appartient pas");
        }
        courses.delete(c);
    }
}
