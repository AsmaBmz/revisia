package com.revisia.auth.repository;

import com.revisia.auth.model.Role;
import com.revisia.auth.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    List<User> findByRoleOrderByLastNameAsc(Role role);

    long countByRole(Role role);
}
