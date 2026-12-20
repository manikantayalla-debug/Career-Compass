package com.careercompass.assessment;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AssessmentQuestionRepository extends JpaRepository<AssessmentQuestion, Long> {

    @Query(
            """
            select aq from AssessmentQuestion aq
            join fetch aq.mcqQuestion q
            join fetch q.topic tp
            join fetch tp.skill s
            join fetch s.technology tech
            where aq.assessment.assessmentId = :assessmentId
              and aq.questionType = com.careercompass.assessment.QuestionType.MCQ
            order by aq.questionOrder asc
            """)
    List<AssessmentQuestion> findMcqQuestionsByAssessmentId(@Param("assessmentId") UUID assessmentId);

    Optional<AssessmentQuestion> findByAssessment_AssessmentIdAndMcqQuestion_QuestionId(
            UUID assessmentId, Long questionId);

    @Query(
            """
            select distinct aq.mcqQuestion.questionId from AssessmentQuestion aq
            where aq.assessment.user.userId = :userId
              and aq.mcqQuestion is not null
            """)
    List<Long> findPreviouslyAssignedMcqIdsByUserId(@Param("userId") UUID userId);
}
