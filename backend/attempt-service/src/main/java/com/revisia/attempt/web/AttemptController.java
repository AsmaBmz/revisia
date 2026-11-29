package com.revisia.attempt.web;

import com.revisia.attempt.dto.AttemptDtos.*;
import com.revisia.attempt.service.AttemptService;
import com.revisia.common.Roles;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** API REST des tentatives (exposée via le gateway sous /api/attempts). */
@RestController
@RequestMapping("/api/attempts")
public class AttemptController {

    private final AttemptService service;

    public AttemptController(AttemptService service) {
        this.service = service;
    }

    /** L'étudiant valide sa tentative et reçoit immédiatement sa note et le détail. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AttemptResult submit(@Valid @RequestBody SubmitAttemptRequest req,
                                @RequestHeader(Roles.H_USER_ID) Long userId,
                                @RequestHeader(Roles.H_USER_ROLE) String role,
                                @RequestHeader(value = Roles.H_USER_NAME, defaultValue = "") String name) {
        Roles.requireStudent(role);
        return service.submit(req, userId, URLDecoder.decode(name, StandardCharsets.UTF_8));
    }

    @GetMapping("/mine")
    public List<AttemptSummary> mine(@RequestHeader(Roles.H_USER_ID) Long userId) {
        return service.mine(userId);
    }

    @GetMapping("/{id}")
    public AttemptResult get(@PathVariable Long id,
                             @RequestHeader(Roles.H_USER_ID) Long userId,
                             @RequestHeader(Roles.H_USER_ROLE) String role) {
        return service.get(id, userId, Roles.TEACHER.equals(role));
    }
}
