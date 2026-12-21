package com.careercompass.assessment.dto;

import com.careercompass.assessment.AssessmentStatus;

public record ViolationResponse(int strikeCount, int maxStrikes, boolean autoSubmitted, AssessmentStatus status) {}
