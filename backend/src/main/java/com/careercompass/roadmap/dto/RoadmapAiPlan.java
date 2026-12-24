package com.careercompass.roadmap.dto;

import java.util.List;

public record RoadmapAiPlan(String summary, List<TopicPlan> topics) {

    public record TopicPlan(Long topicId, Integer sequenceOrder, String priority, List<TaskPlan> tasks) {}

    public record TaskPlan(
            String taskType,
            String title,
            String description,
            Integer targetScorePercentage,
            Integer mcqQuestionsCount,
            Long codingId,
            String resourceUrl) {}
}
