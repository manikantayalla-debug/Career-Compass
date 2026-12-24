package com.careercompass.roadmap;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PracticeProgressRepository extends JpaRepository<PracticeProgress, Long> {

    Optional<PracticeProgress> findByUser_UserIdAndRoadmapTopic_RoadmapTopicId(UUID userId, Long roadmapTopicId);
}
