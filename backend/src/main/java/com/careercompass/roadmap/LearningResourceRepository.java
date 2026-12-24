package com.careercompass.roadmap;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LearningResourceRepository extends JpaRepository<LearningResource, Long> {

    @Query(
            """
            select distinct lr from LearningResource lr
            join fetch lr.topics t
            where t.topicId in :topicIds
            """)
    List<LearningResource> findByTopicIdsWithTopics(@Param("topicIds") List<Long> topicIds);
}
