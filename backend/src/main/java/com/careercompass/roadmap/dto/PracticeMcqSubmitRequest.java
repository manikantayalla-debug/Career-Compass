package com.careercompass.roadmap.dto;

import java.util.Map;

public record PracticeMcqSubmitRequest(Map<Long, String> answers) {}
