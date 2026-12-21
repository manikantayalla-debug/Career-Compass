package com.careercompass.coding.dto;

import com.careercompass.assessment.Difficulty;
import java.util.List;
import java.util.Map;

public record CodingProblemDto(
        Long codingId,
        int order,
        String technologyName,
        String topicName,
        String title,
        Difficulty difficulty,
        String problemStatement,
        String inputFormat,
        String outputFormat,
        String constraints,
        Map<String, String> starterCode,
        int timeLimitMs,
        int memoryLimitMb,
        int points,
        List<SampleTestCaseDto> sampleTestCases) {}
