package com.careercompass.roadmap;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RoadmapTaskRepository extends JpaRepository<RoadmapTask, Long> {

    @Query(
            """
            select t from RoadmapTask t
            left join fetch t.codingQuestion cq
            where t.roadmapTopic.roadmapTopicId in :roadmapTopicIds
            order by t.taskId asc
            """)
    List<RoadmapTask> findByRoadmapTopicIds(@Param("roadmapTopicIds") List<Long> roadmapTopicIds);

    @Query(
            """
            select t from RoadmapTask t
            join fetch t.roadmapTopic rt
            join fetch rt.roadmap r
            where t.taskId = :taskId and r.user.userId = :userId
            """)
    Optional<RoadmapTask> findByIdAndUserId(@Param("taskId") Long taskId, @Param("userId") UUID userId);

    List<RoadmapTask> findByRoadmapTopic_RoadmapTopicIdOrderByTaskIdAsc(Long roadmapTopicId);
}
