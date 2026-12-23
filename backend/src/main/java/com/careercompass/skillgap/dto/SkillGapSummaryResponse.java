package com.careercompass.skillgap.dto;

import com.careercompass.skillgap.ReadinessStatus;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record SkillGapSummaryResponse(
        boolean hasResults,
        UUID assessmentId,
        String careerName,
        BigDecimal readinessScore,
        ReadinessStatus readinessStatus,
        int weakCount,
        int averageCount,
        int strongCount,
        List<SkillGapItemDto> gaps) {

    public static SkillGapSummaryResponse empty(String careerName) {
        return new SkillGapSummaryResponse(
                false, null, careerName, BigDecimal.ZERO, ReadinessStatus.NOT_READY, 0, 0, 0, List.of());
    }
}
