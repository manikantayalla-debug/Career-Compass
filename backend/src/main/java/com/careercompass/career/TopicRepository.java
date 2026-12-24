package com.careercompass.career;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TopicRepository extends JpaRepository<Topic, Long> {

    @Query(
            """
            select tp from Topic tp
            join fetch tp.skill s
            join fetch s.technology tech
            where tech.technologyId in :technologyIds
            order by tech.technologyId asc, s.skillId asc, tp.topicId asc
            """)
    List<Topic> findByTechnologyIds(@Param("technologyIds") List<Long> technologyIds);

    @Query(
            """
            select t from Topic t
            join fetch t.skill s
            join fetch s.technology tech
            order by tech.technologyName asc, s.skillName asc, t.topicName asc
            """)
    List<Topic> findAllWithHierarchy();
}
