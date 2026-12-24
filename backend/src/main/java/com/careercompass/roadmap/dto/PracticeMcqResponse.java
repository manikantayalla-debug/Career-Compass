package com.careercompass.roadmap.dto;

import com.careercompass.assessment.dto.McqQuestionDto;
import java.util.List;

public record PracticeMcqResponse(
        Long taskId, String topicName, int targetScorePercentage, List<McqQuestionDto> questions) {}
