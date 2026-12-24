package com.careercompass.admin.dto;

import jakarta.validation.constraints.NotBlank;

public record AdminTestCaseDto(
        Long testCaseId,
        @NotBlank(message = "Test case input is required") String inputData,
        @NotBlank(message = "Expected output is required") String expectedOutput,
        boolean hidden) {}
