package com.careercompass.admin.dto;

public record AdminMcqItemDto(
        Long questionId,
        String technologyName,
        String topicName,
        String difficulty,
        String questionText,
        Integer points,
        boolean active) {}
