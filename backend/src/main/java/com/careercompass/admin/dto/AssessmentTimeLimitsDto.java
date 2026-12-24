package com.careercompass.admin.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record AssessmentTimeLimitsDto(
        @Min(value = 5, message = "MCQ duration must be between 5 and 180 minutes")
                @Max(value = 180, message = "MCQ duration must be between 5 and 180 minutes")
                int mcqDurationMinutes,
        @Min(value = 5, message = "Coding duration must be between 5 and 180 minutes")
                @Max(value = 180, message = "Coding duration must be between 5 and 180 minutes")
                int codingDurationMinutes) {}
