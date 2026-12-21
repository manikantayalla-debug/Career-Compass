package com.careercompass.coding.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record RunCodeRequest(
        @NotNull(message = "Coding question ID is required") Long codingId,
        @NotBlank(message = "Language is required") String language,
        @NotBlank(message = "Code is required") String code) {}
