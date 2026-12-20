package com.careercompass.assessment.dto;

import java.util.Map;

public record SubmitAssessmentRequest(Map<Long, String> answers, Boolean timedOut) {}
