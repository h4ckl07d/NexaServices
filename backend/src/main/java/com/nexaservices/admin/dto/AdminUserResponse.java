package com.nexaservices.admin.dto;

import com.nexaservices.user.User;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

public record AdminUserResponse(UUID id, String email, String firstName, String lastName, String phone,
                                boolean enabled, Set<String> roles, Instant createdAt, Instant updatedAt) {
    public static AdminUserResponse from(User user) {
        return new AdminUserResponse(user.getId(), user.getEmail(), user.getFirstName(), user.getLastName(),
                user.getPhone(), user.isEnabled(), user.getRoles().stream().map(role -> role.getName())
                .collect(Collectors.toUnmodifiableSet()), user.getCreatedAt(), user.getUpdatedAt());
    }
}
