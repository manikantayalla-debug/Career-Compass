package com.careercompass.roadmap.dto;

import com.careercompass.roadmap.RoadmapStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record RoadmapResponse(
        boolean hasRoadmap,
        UUID roadmapId,
        UUID assessmentId,
        String careerName,
        String aiModelUsed,
        String summary,
        RoadmapStatus status,
        Instant createdAt,
        int totalTasks,
        int completedTasks,
        int completionPercentage,
        List<RoadmapTopicDto> topics) {

    public static RoadmapResponse empty(String careerName) {
        return new RoadmapResponse(false, null, null, careerName, null, null, null, null, 0, 0, 0, List.of());
    }
}
