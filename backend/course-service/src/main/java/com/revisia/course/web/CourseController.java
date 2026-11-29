package com.revisia.course.web;

import com.revisia.common.Roles;
import com.revisia.course.dto.CourseDto;
import com.revisia.course.model.Course;
import com.revisia.course.service.CourseService;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/** API REST des cours (exposée via le gateway sous /api/courses). */
@RestController
@RequestMapping("/api/courses")
public class CourseController {

    private final CourseService service;

    public CourseController(CourseService service) {
        this.service = service;
    }

    /** Dépôt d'un cours (multipart/form-data) : titre, description, PDF et image de couverture facultative. */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public CourseDto upload(@RequestParam String title,
                            @RequestParam(required = false) String description,
                            @RequestPart("pdf") MultipartFile pdf,
                            @RequestPart(value = "cover", required = false) MultipartFile cover,
                            @RequestHeader(Roles.H_USER_ID) Long userId,
                            @RequestHeader(Roles.H_USER_ROLE) String role,
                            @RequestHeader(value = Roles.H_USER_NAME, defaultValue = "") String name) {
        Roles.requireTeacher(role);
        String teacherName = URLDecoder.decode(name, StandardCharsets.UTF_8);
        return CourseDto.of(service.create(title, description, pdf, cover, userId, teacherName));
    }

    @GetMapping("/mine")
    public List<CourseDto> mine(@RequestHeader(Roles.H_USER_ID) Long userId,
                                @RequestHeader(Roles.H_USER_ROLE) String role) {
        Roles.requireTeacher(role);
        return service.byTeacher(userId).stream().map(CourseDto::of).toList();
    }

    @GetMapping("/{id}")
    public CourseDto get(@PathVariable Long id) {
        return CourseDto.of(service.get(id));
    }

    /** Aperçu du texte extrait (pour que l'enseignant vérifie ce que l'IA va lire). */
    @GetMapping("/{id}/text")
    public Map<String, Object> text(@PathVariable Long id, @RequestHeader(Roles.H_USER_ROLE) String role) {
        Roles.requireTeacher(role);
        Course c = service.get(id);
        return Map.of("id", c.getId(), "text", c.getTextContent());
    }

    /** Image de couverture (route publique : utilisée directement dans les balises <img>). */
    @GetMapping("/{id}/cover")
    public ResponseEntity<Resource> cover(@PathVariable Long id) {
        Course c = service.get(id);
        MediaType type = c.getCoverPath().endsWith(".png") ? MediaType.IMAGE_PNG : MediaType.IMAGE_JPEG;
        return ResponseEntity.ok()
                .contentType(type)
                .cacheControl(CacheControl.maxAge(1, TimeUnit.HOURS))
                .body(new FileSystemResource(c.getCoverPath()));
    }

    /** Le PDF original, affiché dans le navigateur. */
    @GetMapping("/{id}/pdf")
    public ResponseEntity<Resource> pdf(@PathVariable Long id) {
        Course c = service.get(id);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + c.getOriginalFileName() + "\"")
                .body(new FileSystemResource(c.getPdfPath()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id,
                       @RequestHeader(Roles.H_USER_ID) Long userId,
                       @RequestHeader(Roles.H_USER_ROLE) String role) {
        Roles.requireTeacher(role);
        service.delete(id, userId);
    }
}
