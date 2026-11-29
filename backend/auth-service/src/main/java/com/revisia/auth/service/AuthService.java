package com.revisia.auth.service;

import com.revisia.auth.dto.AuthDtos.*;
import com.revisia.auth.model.User;
import com.revisia.auth.repository.UserRepository;
import com.revisia.common.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    public AuthService(UserRepository users, PasswordEncoder encoder, JwtService jwt) {
        this.users = users;
        this.encoder = encoder;
        this.jwt = jwt;
    }

    public AuthResponse register(RegisterRequest req) {
        if (users.existsByEmailIgnoreCase(req.email())) {
            throw new ApiException(HttpStatus.CONFLICT, "Cet e-mail est déjà utilisé");
        }
        User u = new User();
        u.setFirstName(req.firstName().trim());
        u.setLastName(req.lastName().trim());
        u.setEmail(req.email().trim().toLowerCase());
        u.setPasswordHash(encoder.encode(req.password()));
        u.setRole(req.role());
        u.setProgram(req.program());
        users.save(u);
        return new AuthResponse(jwt.generate(u), UserDto.of(u));
    }

    public AuthResponse login(LoginRequest req) {
        User u = users.findByEmailIgnoreCase(req.email().trim())
                .filter(found -> encoder.matches(req.password(), found.getPasswordHash()))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "E-mail ou mot de passe incorrect"));
        return new AuthResponse(jwt.generate(u), UserDto.of(u));
    }

    public UserDto me(Long id) {
        return users.findById(id).map(UserDto::of)
                .orElseThrow(() -> ApiException.notFound("Utilisateur introuvable"));
    }
}
