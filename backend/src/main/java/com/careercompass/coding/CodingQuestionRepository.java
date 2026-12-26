package com.careercompass.coding;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CodingQuestionRepository extends JpaRepository<CodingQuestion, Long> {

    @Query(
            """
            select cq from CodingQuestion cq
            join fetch cq.topic tp
            join fetch tp.skill s
            join fetch s.technology tech
            where cq.active = true and tech.technologyId in :technologyIds
            order by cq.codingId asc
            """)
    List<CodingQuestion> findActiveByTechnologyIds(@Param("technologyIds") List<Long> technologyIds);

    @Query(
            """
            select cq from CodingQuestion cq
            join fetch cq.topic tp
            join fetch tp.skill s
            join fetch s.technology tech
            where cq.active = true
            order by cq.codingId asc
            """)
    List<CodingQuestion> findAllActive();

    @Query(
            """
            select cq from CodingQuestion cq
            join fetch cq.topic tp
            join fetch tp.skill s
            join fetch s.technology tech
            where cq.active = false and tp.topicId = :topicId
            order by cq.codingId asc
            """)
    List<CodingQuestion> findPracticePoolByTopicId(@Param("topicId") Long topicId);

    @Query(
            """
            select cq from CodingQuestion cq
            join fetch cq.topic tp
            join fetch tp.skill s
            join fetch s.technology tech
            order by cq.codingId asc
            """)
    List<CodingQuestion> findAllWithHierarchy();
}
