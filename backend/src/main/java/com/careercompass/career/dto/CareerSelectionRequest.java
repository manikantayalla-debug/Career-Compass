package com.careercompass.career.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record CareerSelectionRequest(
        @NotNull(message = "Career ID is required") Long careerId,
        @NotEmpty(message = "Select at least one technology") List<Long> technologyIds) {}
