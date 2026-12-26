package com.careercompass.assessment;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface McqQuestionRepository extends JpaRepository<McqQuestion, Long> {

    @Query(
            """
            select q from McqQuestion q
            join fetch q.topic tp
            join fetch tp.skill s
            join fetch s.technology tech
            where q.active = true and tech.technologyId in :technologyIds
            order by q.questionId asc
            """)
    List<McqQuestion> findActiveByTechnologyIds(@Param("technologyIds") List<Long> technologyIds);

    @Query(
            """
            select q from McqQuestion q
            join fetch q.topic tp
            join fetch tp.skill s
            join fetch s.technology tech
            where q.active = true and tp.topicId = :topicId
            order by q.questionId asc
            """)
    List<McqQuestion> findActiveByTopicId(@Param("topicId") Long topicId);

    @Query(
            """
            select q from McqQuestion q
            join fetch q.topic tp
            join fetch tp.skill s
            join fetch s.technology tech
            where q.active = false and tp.topicId = :topicId
            order by q.questionId asc
            """)
    List<McqQuestion> findPracticePoolByTopicId(@Param("topicId") Long topicId);

    @Query(
            """
            select q from McqQuestion q
            join fetch q.topic tp
            join fetch tp.skill s
            join fetch s.technology tech
            order by q.questionId asc
            """)
    List<McqQuestion> findAllWithHierarchy();
}
