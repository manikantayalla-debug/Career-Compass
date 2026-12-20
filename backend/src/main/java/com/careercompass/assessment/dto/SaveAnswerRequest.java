package com.careercompass.assessment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record SaveAnswerRequest(
        @NotNull(message = "Question ID is required") Long questionId,
        @NotBlank(message = "Selected option ID is required") String selectedOptionId,
        Integer timeTakenSeconds) {}
