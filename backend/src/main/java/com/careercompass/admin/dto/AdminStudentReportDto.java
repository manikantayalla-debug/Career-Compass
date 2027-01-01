package com.careercompass.admin.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record AdminStudentReportDto(
        UUID assessmentId,
        UUID userId,
        String studentName,
        String email,
        String careerName,
        BigDecimal mcqScore,
        BigDecimal codingScore,
        int readiness,
        String status,
        int strikeCount,
        Instant completedAt) {}
