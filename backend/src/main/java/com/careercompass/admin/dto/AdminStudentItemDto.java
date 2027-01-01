package com.careercompass.admin.dto;

import java.time.Instant;
import java.util.UUID;

public record AdminStudentItemDto(
        UUID userId,
        String fullName,
        String email,
        String prnRollNo,
        String careerName,
        int assessmentCount,
        Instant createdAt) {}
