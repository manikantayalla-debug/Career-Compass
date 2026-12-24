package com.careercompass.admin.dto;

import java.util.List;
import java.util.Map;

public record AdminCodingItemDto(
        Long codingId,
        Long topicId,
        String technologyName,
        String topicName,
        String title,
        String difficulty,
        String problemStatement,
        String inputFormat,
        String outputFormat,
        String constraints,
        Map<String, String> starterCode,
        Integer points,
        boolean active,
        List<AdminTestCaseDto> testCases) {}
