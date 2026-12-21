package com.careercompass.coding.dto;

import java.math.BigDecimal;
import java.util.List;

public record CodingExecutionResponse(
        Long codingId,
        String language,
        String executionStatus,
        int passedCount,
        int totalCount,
        BigDecimal scoreAwarded,
        BigDecimal assessmentCodingScore,
        BigDecimal assessmentTotalScore,
        List<TestCaseRunResultDto> results) {}
