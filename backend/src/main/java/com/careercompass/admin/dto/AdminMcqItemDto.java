package com.careercompass.admin.dto;

import com.careercompass.assessment.McqOption;
import java.util.List;

public record AdminMcqItemDto(
        Long questionId,
        Long topicId,
        String technologyName,
        String topicName,
        String difficulty,
        String questionText,
        List<McqOption> options,
        String correctOptionId,
        String explanation,
        Integer points,
        boolean active) {}
