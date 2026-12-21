package com.careercompass.coding.dto;

import java.util.List;
import java.util.UUID;

public record CodingSessionResponse(
        UUID assessmentId, String careerName, int strikeCount, int maxStrikes, List<CodingProblemDto> problems) {}
