package com.careercompass.roadmap;

import com.careercompass.assessment.McqOption;
import com.careercompass.roadmap.dto.RoadmapAiPlan;
import com.careercompass.roadmap.dto.RoadmapGenerationInput;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface RoadmapAiClient {

    Optional<AiGenerationResult> generateRoadmap(RoadmapGenerationInput input);

    List<GeneratedPracticeMcq> generatePracticeMcqs(
            String topicName, String technologyName, String taskFocus, int count);

    Optional<GeneratedPracticeCoding> generatePracticeCoding(
            String topicName, String technologyName, String taskFocus, List<String> excludedTitles);

    record AiGenerationResult(String modelUsed, RoadmapAiPlan plan, Map<String, Object> rawPayload) {}

    record GeneratedPracticeMcq(
            String questionText, List<McqOption> options, String correctOptionId, String explanation) {}

    record GeneratedPracticeCoding(
            String title,
            String difficulty,
            String problemStatement,
            String inputFormat,
            String outputFormat,
            String constraints,
            Map<String, String> starterCode,
            Map<String, String> driverCode,
            String referenceSolutionPython,
            List<GeneratedTestCase> sampleTestCases,
            List<GeneratedTestCase> hiddenTestCases) {}

    record GeneratedTestCase(String inputData, String expectedOutput) {}
}
