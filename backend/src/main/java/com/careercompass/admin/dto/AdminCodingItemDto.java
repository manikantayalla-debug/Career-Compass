package com.careercompass.admin.dto;

public record AdminCodingItemDto(
        Long codingId,
        String technologyName,
        String topicName,
        String title,
        String difficulty,
        Integer points,
        boolean active) {}
