package com.careercompass.roadmap.dto;

import com.careercompass.roadmap.RoadmapPriority;
import com.careercompass.roadmap.RoadmapTopicStatus;
import java.util.List;

public record RoadmapTopicDto(
        Long roadmapTopicId,
        Long topicId,
        String topicName,
        String skillName,
        String technologyName,
        Integer sequenceOrder,
        RoadmapPriority priority,
        RoadmapTopicStatus status,
        int completedTasksCount,
        int totalTasksCount,
        List<RoadmapTaskDto> tasks) {}
