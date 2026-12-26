package com.careercompass.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "Full name is required")
                @Size(max = 150, message = "Full name must not exceed 150 characters")
                String fullName,
        @NotBlank(message = "Email is required")
                @Email(regexp = AuthValidation.EMAIL_REGEX, message = AuthValidation.EMAIL_MESSAGE)
                @Size(max = 255, message = "Email must not exceed 255 characters")
                String email,
        @NotBlank(message = "Password is required")
                @Size(min = 6, max = 72, message = "Password must be between 6 and 72 characters")
                @Pattern(regexp = AuthValidation.PASSWORD_REGEX, message = AuthValidation.PASSWORD_MESSAGE)
                String password,
        @Size(max = 50, message = "PRN / Roll No must not exceed 50 characters") String prnRollNo) {
    public RegisterRequest {
        email = email == null ? null : email.trim();
    }
}
