package com.careercompass.admin.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record RecentActivityItemDto(
        UUID assessmentId,
        String studentName,
        String careerName,
        BigDecimal score,
        String readinessStatus,
        Instant completedAt) {}
