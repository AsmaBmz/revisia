package com.revisia.auth.web;

import com.revisia.auth.dto.AuthDtos.UserDto;
import com.revisia.auth.model.Role;
import com.revisia.auth.repository.UserRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** API interne (non routée par le gateway) : utilisée par attempt-service pour générer ses données de test. */
@RestController
@RequestMapping("/internal/users")
public class InternalUserController {

    private final UserRepository users;

    public InternalUserController(UserRepository users) {
        this.users = users;
    }

    @GetMapping("/students")
    public List<UserDto> students() {
        return users.findByRoleOrderByLastNameAsc(Role.STUDENT).stream().map(UserDto::of).toList();
    }
}
