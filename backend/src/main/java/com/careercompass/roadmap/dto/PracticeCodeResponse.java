package com.careercompass.roadmap.dto;

import com.careercompass.coding.dto.CodingExecutionResponse;

public record PracticeCodeResponse(
        CodingExecutionResponse execution, boolean taskCompleted, RoadmapResponse roadmap) {}
