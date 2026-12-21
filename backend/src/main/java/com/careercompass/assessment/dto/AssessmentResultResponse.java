package com.careercompass.assessment.dto;

import com.careercompass.assessment.AssessmentStatus;
import com.careercompass.assessment.AssessmentType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record AssessmentResultResponse(
        UUID assessmentId,
        AssessmentType assessmentType,
        AssessmentStatus status,
        int totalQuestions,
        int answeredCount,
        int correctCount,
        int earnedPoints,
        int totalPoints,
        BigDecimal mcqScore,
        BigDecimal totalScore,
        int strikeCount,
        Instant completedAt,
        List<TechnologyBreakdownDto> breakdown) {}
