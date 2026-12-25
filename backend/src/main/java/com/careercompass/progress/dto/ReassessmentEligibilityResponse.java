package com.careercompass.progress.dto;

import java.math.BigDecimal;

public record ReassessmentEligibilityResponse(
        boolean eligible,
        String reason,
        String careerName,
        boolean hasBaselineCompleted,
        BigDecimal baselineScore,
        BigDecimal targetScore,
        boolean hasRoadmap,
        boolean roadmapCompleted,
        int completedTasks,
        int totalTasks,
        int completionPercentage,
        int reassessmentAttempts,
        BigDecimal latestReassessmentScore,
        boolean hasInProgressReassessment) {}
