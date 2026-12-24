package com.careercompass.roadmap;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RoadmapTopicRepository extends JpaRepository<RoadmapTopic, Long> {

    @Query(
            """
            select rt from RoadmapTopic rt
            join fetch rt.topic tp
            join fetch tp.skill s
            join fetch s.technology tech
            where rt.roadmap.roadmapId = :roadmapId
            order by rt.sequenceOrder asc
            """)
    List<RoadmapTopic> findByRoadmapIdWithHierarchy(@Param("roadmapId") UUID roadmapId);
}
