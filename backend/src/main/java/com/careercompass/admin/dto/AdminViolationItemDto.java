package com.careercompass.admin.dto;

import java.time.Instant;
import java.util.UUID;

public record AdminViolationItemDto(
        Long violationId,
        UUID assessmentId,
        String studentName,
        String email,
        String violationType,
        int strikeNumber,
        Instant loggedAt,
        String snapshotData) {}
