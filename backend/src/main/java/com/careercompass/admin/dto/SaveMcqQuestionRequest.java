package com.careercompass.admin.dto;

import com.careercompass.assessment.Difficulty;
import com.careercompass.assessment.McqOption;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record SaveMcqQuestionRequest(
        @NotNull(message = "Topic is required") Long topicId,
        @NotNull(message = "Difficulty is required") Difficulty difficulty,
        @NotBlank(message = "Question text is required") String questionText,
        @NotEmpty(message = "Options are required") List<McqOption> options,
        @NotBlank(message = "Correct option is required") String correctOptionId,
        String explanation,
        @NotNull(message = "Points are required")
                @Min(value = 1, message = "Points must be between 1 and 5")
                @Max(value = 5, message = "Points must be between 1 and 5")
                Integer points) {}
