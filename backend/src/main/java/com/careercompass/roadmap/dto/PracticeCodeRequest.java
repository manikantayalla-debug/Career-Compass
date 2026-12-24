package com.careercompass.roadmap.dto;

import jakarta.validation.constraints.NotBlank;

public record PracticeCodeRequest(@NotBlank String language, @NotBlank String code) {}
