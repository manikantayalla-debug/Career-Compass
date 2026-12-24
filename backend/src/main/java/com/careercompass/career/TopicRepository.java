package com.careercompass.career;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface TopicRepository extends JpaRepository<Topic, Long> {

    @Query(
            """
            select t from Topic t
            join fetch t.skill s
            join fetch s.technology tech
            order by tech.technologyName asc, s.skillName asc, t.topicName asc
            """)
    List<Topic> findAllWithHierarchy();
}
