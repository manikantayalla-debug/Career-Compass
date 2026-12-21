package com.careercompass.assessment.dto;

import java.math.BigDecimal;

public record TechnologyBreakdownDto(String technologyName, int correctCount, int totalCount, BigDecimal percentage) {}
