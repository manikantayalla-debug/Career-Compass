package com.careercompass.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @NotBlank(message = "Email is required")
                @Email(regexp = AuthValidation.EMAIL_REGEX, message = AuthValidation.EMAIL_MESSAGE)
                String email,
        @NotBlank(message = "Password is required") String password) {
    public LoginRequest {
        email = email == null ? null : email.trim();
    }
}
