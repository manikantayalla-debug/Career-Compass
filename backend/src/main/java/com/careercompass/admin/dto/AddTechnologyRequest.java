package com.careercompass.admin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AddTechnologyRequest(
        @NotBlank(message = "Technology name is required") @Size(max = 120) String name,
        String description,
        @Size(max = 150) String defaultTopicName) {}
