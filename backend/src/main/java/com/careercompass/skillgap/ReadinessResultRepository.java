package com.careercompass.skillgap;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ReadinessResultRepository extends JpaRepository<ReadinessResult, Long> {

    Optional<ReadinessResult> findByAssessment_AssessmentId(UUID assessmentId);

    Optional<ReadinessResult> findFirstByUser_UserIdOrderByEvaluatedAtDesc(UUID userId);

    void deleteByAssessment_AssessmentId(UUID assessmentId);

    @Query("select coalesce(avg(r.readinessScore), 0) from ReadinessResult r")
    BigDecimal findAverageReadinessScore();
}
