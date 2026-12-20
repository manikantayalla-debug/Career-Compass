package com.careercompass.assessment.dto;

import com.careercompass.assessment.ViolationType;
import jakarta.validation.constraints.NotNull;

public record LogViolationRequest(
        @NotNull(message = "Violation type is required") ViolationType violationType, String snapshotData) {}
