package com.nexaservices.user;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {
    Optional<User> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    long countByEnabledTrue();
    long countByRoles_Name(String roleName);
    long countByEnabledTrueAndRoles_Name(String roleName);
}
