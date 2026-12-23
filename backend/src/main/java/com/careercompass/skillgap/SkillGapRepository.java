package com.careercompass.skillgap;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SkillGapRepository extends JpaRepository<SkillGap, Long> {

    @Query(
            """
            select sg from SkillGap sg
            join fetch sg.skill s
            join fetch s.technology tech
            left join fetch sg.topic tp
            where sg.assessment.assessmentId = :assessmentId
            order by sg.performancePercentage asc, sg.gapId asc
            """)
    List<SkillGap> findByAssessmentIdWithDetails(@Param("assessmentId") UUID assessmentId);

    void deleteByAssessment_AssessmentId(UUID assessmentId);
}
