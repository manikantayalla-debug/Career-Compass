package com.careercompass.roadmap;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PracticeProgressRepository extends JpaRepository<PracticeProgress, Long> {

    Optional<PracticeProgress> findByUser_UserIdAndRoadmapTopic_RoadmapTopicId(UUID userId, Long roadmapTopicId);

    @Modifying
    @Query("delete from PracticeProgress p where p.user.userId = :userId")
    void deleteByUserId(@Param("userId") UUID userId);
}
