package com.careercompass.skillgap.dto;

import com.careercompass.assessment.AssessmentStatus;
import com.careercompass.skillgap.ReadinessStatus;
import java.math.BigDecimal;
import java.util.List;

public record DashboardResponse(
        String studentName,
        String email,
        String careerName,
        List<String> selectedTechnologies,
        boolean hasAssessment,
        AssessmentStatus assessmentStatus,
        BigDecimal mcqScore,
        BigDecimal codingScore,
        BigDecimal totalScore,
        BigDecimal readinessScore,
        ReadinessStatus readinessStatus,
        int skillsToImproveCount,
        List<SkillGapItemDto> topGaps) {}
