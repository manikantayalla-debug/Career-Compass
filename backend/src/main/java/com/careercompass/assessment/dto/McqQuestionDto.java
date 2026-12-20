package com.careercompass.assessment.dto;

import com.careercompass.assessment.Difficulty;
import com.careercompass.assessment.McqOption;
import java.util.List;

public record McqQuestionDto(
        Long questionId,
        int order,
        String technologyName,
        String skillName,
        String topicName,
        Difficulty difficulty,
        String questionText,
        List<McqOption> options,
        int points) {}
