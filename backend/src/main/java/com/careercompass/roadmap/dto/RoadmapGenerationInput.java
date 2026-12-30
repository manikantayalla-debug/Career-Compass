package com.careercompass.roadmap.dto;

import java.math.BigDecimal;
import java.util.List;

public record RoadmapGenerationInput(
        String careerName,
        List<String> selectedTechnologies,
        BigDecimal readinessScore,
        String readinessStatus,
        List<TopicSignal> topicSignals,
        List<CodingFailureSignal> codingFailures,
        List<McqFailureSignal> mcqFailures,
        List<AvailableCodingProblem> availableCodingProblems,
        List<AvailableResource> availableResources) {

    public record TopicSignal(
            Long topicId,
            String topicName,
            String skillName,
            String technologyName,
            BigDecimal performancePercentage,
            String performanceLevel) {}

    public record CodingFailureSignal(
            Long codingId,
            String title,
            Long topicId,
            String difficulty,
            String language,
            String executionStatus,
            String failureCategory,
            int testCasesPassed,
            int totalTestCases,
            String stderrSummary,
            String codeSnippet) {}

    public record McqFailureSignal(Long topicId, String topicName, String questionSnippet) {}

    public record AvailableCodingProblem(Long codingId, Long topicId, String title, String difficulty) {}

    public record AvailableResource(Long topicId, String title, String url, String resourceType) {}
}
