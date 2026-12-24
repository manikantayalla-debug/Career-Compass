package com.careercompass.roadmap.dto;

import com.careercompass.roadmap.RoadmapTaskType;
import java.math.BigDecimal;
import java.time.Instant;

public record RoadmapTaskDto(
        Long taskId,
        RoadmapTaskType taskType,
        String title,
        String description,
        Integer targetScorePercentage,
        Integer mcqQuestionsCount,
        Long codingId,
        String codingTitle,
        String resourceUrl,
        boolean completed,
        BigDecimal studentScore,
        Instant completedAt) {}
