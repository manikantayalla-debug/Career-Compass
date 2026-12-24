package com.careercompass.admin.dto;

import java.util.List;

public record AdminContentResponse(
        long totalMcqCount,
        long activeMcqCount,
        long totalCodingCount,
        long activeCodingCount,
        List<AdminTopicDto> topics,
        List<AdminMcqItemDto> mcqQuestions,
        List<AdminCodingItemDto> codingQuestions) {}
