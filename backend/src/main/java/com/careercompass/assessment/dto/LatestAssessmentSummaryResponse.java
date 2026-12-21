package com.careercompass.assessment.dto;

import com.careercompass.assessment.AssessmentStatus;
import com.careercompass.assessment.AssessmentType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record LatestAssessmentSummaryResponse(
        boolean hasAssessment,
        UUID assessmentId,
        AssessmentType assessmentType,
        AssessmentStatus status,
        BigDecimal mcqScore,
        BigDecimal codingScore,
        BigDecimal totalScore,
        int strikeCount,
        Instant startedAt,
        Instant completedAt) {

    public static LatestAssessmentSummaryResponse none() {
        return new LatestAssessmentSummaryResponse(false, null, null, null, null, null, null, 0, null, null);
    }
}
