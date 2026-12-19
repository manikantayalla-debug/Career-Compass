package com.careercompass.auth.dto;

import com.careercompass.user.Role;
import com.careercompass.user.User;
import java.time.Instant;
import java.util.UUID;

public record UserResponse(
        UUID userId, String fullName, String email, Role role, String prnRollNo, boolean isActive, Instant createdAt) {

    public static UserResponse from(User user) {
        return new UserResponse(
                user.getUserId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole(),
                user.getPrnRollNo(),
                user.isActive(),
                user.getCreatedAt());
    }
}
