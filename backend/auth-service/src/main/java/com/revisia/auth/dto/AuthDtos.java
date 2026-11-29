package com.revisia.auth.dto;

import com.revisia.auth.model.Role;
import com.revisia.auth.model.User;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** DTO (objets échangés en JSON) du service d'authentification. */
public final class AuthDtos {

    private AuthDtos() {
    }

    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank String password) {
    }

    public record RegisterRequest(
            @NotBlank String firstName,
            @NotBlank String lastName,
            @NotBlank @Email String email,
            @NotBlank @Size(min = 6, message = "6 caractères minimum") String password,
            @NotNull Role role,
            String program) {
    }

    public record UserDto(Long id, String firstName, String lastName, String email, Role role, String program) {
        public static UserDto of(User u) {
            return new UserDto(u.getId(), u.getFirstName(), u.getLastName(), u.getEmail(), u.getRole(), u.getProgram());
        }
    }

    public record AuthResponse(String token, UserDto user) {
    }
}
