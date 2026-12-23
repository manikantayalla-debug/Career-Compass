package com.careercompass.skillgap.dto;

import com.careercompass.skillgap.PerformanceLevel;
import java.math.BigDecimal;

public record SkillGapItemDto(
        Long gapId,
        Long skillId,
        String skillName,
        Long topicId,
        String topicName,
        String technologyName,
        BigDecimal performancePercentage,
        PerformanceLevel performanceLevel,
        int targetPercentage,
        String priorityLabel) {}
