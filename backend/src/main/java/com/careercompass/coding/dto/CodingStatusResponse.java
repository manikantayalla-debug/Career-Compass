package com.careercompass.coding.dto;

import java.math.BigDecimal;

public record CodingStatusResponse(
        boolean mcqCompleted, boolean codingCompleted, boolean codingInProgress, BigDecimal codingScore) {}
