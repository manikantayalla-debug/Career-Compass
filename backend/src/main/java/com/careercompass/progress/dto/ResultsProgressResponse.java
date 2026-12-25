package com.careercompass.progress.dto;

import com.careercompass.assessment.AssessmentStatus;
import com.careercompass.assessment.AssessmentType;
import com.careercompass.skillgap.PerformanceLevel;
import com.careercompass.skillgap.ReadinessStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ResultsProgressResponse(
        String studentName,
        String email,
        String careerName,
        boolean hasCompletedAssessment,
        BigDecimal baselineScore,
        BigDecimal latestScore,
        BigDecimal scoreDelta,
        BigDecimal overallReadiness,
        ReadinessStatus readinessStatus,
        int roadmapCompletedTasks,
        int roadmapTotalTasks,
        int roadmapCompletionPercentage,
        List<AssessmentAttemptDto> attempts,
        List<TopicProgressDto> topicProgress) {

    public record AssessmentAttemptDto(
            UUID assessmentId,
            AssessmentType assessmentType,
            AssessmentStatus status,
            BigDecimal mcqScore,
            BigDecimal codingScore,
            BigDecimal totalScore,
            BigDecimal readinessScore,
            Instant startedAt,
            Instant completedAt) {}

    public record TopicProgressDto(
            Long topicId,
            String topicName,
            String technologyName,
            BigDecimal baselinePercentage,
            BigDecimal latestPercentage,
            BigDecimal deltaPercentage,
            PerformanceLevel performanceLevel) {}
}
