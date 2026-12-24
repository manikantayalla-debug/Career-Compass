package com.careercompass.admin.dto;

import com.careercompass.assessment.Difficulty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.Map;

public record SaveCodingQuestionRequest(
        @NotNull(message = "Topic is required") Long topicId,
        @NotBlank(message = "Title is required") String title,
        @NotNull(message = "Difficulty is required") Difficulty difficulty,
        @NotBlank(message = "Problem statement is required") String problemStatement,
        @NotBlank(message = "Input format is required") String inputFormat,
        @NotBlank(message = "Output format is required") String outputFormat,
        String constraints,
        Map<String, String> starterCode,
        @NotNull(message = "Points are required")
                @Min(value = 1, message = "Points must be between 1 and 25")
                @Max(value = 25, message = "Points must be between 1 and 25")
                Integer points,
        @NotEmpty(message = "At least one test case is required") @Valid List<AdminTestCaseDto> testCases) {}
