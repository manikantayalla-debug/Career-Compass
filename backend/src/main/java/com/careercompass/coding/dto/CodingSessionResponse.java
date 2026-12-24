package com.careercompass.coding.dto;

import java.util.List;
import java.util.UUID;

public record CodingSessionResponse(
        UUID assessmentId,
        String careerName,
        int strikeCount,
        int maxStrikes,
        int durationMinutes,
        List<CodingProblemDto> problems) {

    public CodingSessionResponse(
            UUID assessmentId, String careerName, int strikeCount, int maxStrikes, List<CodingProblemDto> problems) {
        this(assessmentId, careerName, strikeCount, maxStrikes, 30, problems);
    }
}
