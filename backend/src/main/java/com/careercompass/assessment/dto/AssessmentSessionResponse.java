package com.careercompass.assessment.dto;

import com.careercompass.assessment.AssessmentStatus;
import com.careercompass.assessment.AssessmentType;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record AssessmentSessionResponse(
        UUID assessmentId,
        AssessmentType assessmentType,
        AssessmentStatus status,
        String careerName,
        int durationMinutes,
        int strikeCount,
        int maxStrikes,
        Instant startedAt,
        Instant expiresAt,
        List<McqQuestionDto> questions,
        Map<Long, String> savedAnswers) {}
