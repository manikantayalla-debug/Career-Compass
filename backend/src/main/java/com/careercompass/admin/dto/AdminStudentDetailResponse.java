package com.careercompass.admin.dto;

import com.careercompass.progress.dto.ResultsProgressResponse.AssessmentAttemptDto;
import com.careercompass.progress.dto.ResultsProgressResponse.TopicProgressDto;
import com.careercompass.skillgap.ReadinessStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record AdminStudentDetailResponse(
        UUID userId,
        String fullName,
        String email,
        String prnRollNo,
        String careerName,
        Instant createdAt,
        BigDecimal baselineScore,
        BigDecimal latestScore,
        BigDecimal scoreDelta,
        BigDecimal overallReadiness,
        ReadinessStatus readinessStatus,
        int roadmapCompletedTasks,
        int roadmapTotalTasks,
        int roadmapCompletionPercentage,
        List<AssessmentAttemptDto> attempts,
        List<TopicProgressDto> topicProgress,
        List<AdminViolationItemDto> violations) {}
