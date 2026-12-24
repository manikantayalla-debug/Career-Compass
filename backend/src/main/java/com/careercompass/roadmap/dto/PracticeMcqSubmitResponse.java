package com.careercompass.roadmap.dto;

import java.math.BigDecimal;
import java.util.List;

public record PracticeMcqSubmitResponse(
        Long taskId,
        int correctCount,
        int totalCount,
        BigDecimal scorePercentage,
        boolean passed,
        List<QuestionFeedback> feedback,
        RoadmapResponse roadmap) {

    public record QuestionFeedback(
            Long questionId,
            String questionText,
            String selectedOptionId,
            String correctOptionId,
            boolean correct,
            String explanation) {}
}
