package com.revisia.auth.web;

import com.revisia.auth.dto.AuthDtos.*;
import com.revisia.auth.model.Role;
import com.revisia.auth.repository.UserRepository;
import com.revisia.auth.service.AuthService;
import com.revisia.common.Roles;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** API REST d'authentification (exposée via le gateway sous /api/auth). */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final UserRepository users;

    public AuthController(AuthService authService, UserRepository users) {
        this.authService = authService;
        this.users = users;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest req) {
        return authService.register(req);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest req) {
        return authService.login(req);
    }

    @GetMapping("/me")
    public UserDto me(@RequestHeader(Roles.H_USER_ID) Long userId) {
        return authService.me(userId);
    }

    /** Liste des étudiants (pour l'enseignant). */
    @GetMapping("/students")
    public List<UserDto> students(@RequestHeader(Roles.H_USER_ROLE) String role) {
        Roles.requireTeacher(role);
        return users.findByRoleOrderByLastNameAsc(Role.STUDENT).stream().map(UserDto::of).toList();
    }
}
